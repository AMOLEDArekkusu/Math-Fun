package my.edu.utar.individualasm;

import android.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GameActivity extends AppCompatActivity {
    private TextView questionText;
    private TextView questionPromptHint;
    private TextView modeBadgeText;
    private TextView streakText;
    private LinearLayout optionsContainer;
    private TextView scoreText;
    private TextView timerText;
    private ProgressBar timerProgressBar;
    private final List<Button> currentOptionButtons = new ArrayList<>();
    private int currentScore = 0;
    private int totalQuestions = 0;
    private int questionsAnswered = 0;
    private String gameMode;
    private boolean isHardMode;
    private final Random random = new Random();
    private CountDownTimer timer;
    private MediaPlayer correctSoundPlayer;
    private MediaPlayer wrongSoundPlayer;
    private static final int TIMER_DURATION = 30000; // 30 seconds
    private static final int TIME_REDUCTION = 5000; // 5 seconds reduction
    private static final int CORRECT_ANSWERS_THRESHOLD = 10; // Threshold for time reduction
    private static final int MIN_TIMER_DURATION = 10000; // Minimum 10 seconds
    private int currentTimerDuration = TIMER_DURATION; // Track current timer duration
    private int consecutiveCorrectAnswers = 0; // Track consecutive correct answers
    private static final String[] NUMBER_WORDS = {
            "zero", "one", "two", "three", "four", "five",
            "six", "seven", "eight", "nine", "ten"
    };
    private String correctAnswer;
    private FrameLayout pauseMenuContainer;
    private View pauseMenuView;
    private boolean isPaused = false;
    private boolean isGameOver = false;
    private boolean isAwaitingNextQuestion = false;
    private Runnable pendingNextQuestionRunnable;
    private long timeRemaining = TIMER_DURATION;
    private GridLayout emojiGrid;
    private static final String[] EMOJIS = {
        "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯",  // Animals
        "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🍒", "🍑",   // Fruits
        "⚽", "🏀", "🏈", "⚾", "🎾", "🏐", "🏉", "🎱", "🏓", "🏸",    // Sports
        "🌟", "⭐", "✨", "🌙", "☀️", "⛅", "☁️", "🌈", "❄️", "🌸"      // Nature
    };
    private static final int TIMER_UPDATE_INTERVAL = 16; // ~60fps for smooth animation

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Hide navigation and status bars cleanly with WindowInsetsControllerCompat
        hideSystemUI();

        setContentView(R.layout.activity_game);

        // Initialize views
        questionText = findViewById(R.id.questionText);
        questionPromptHint = findViewById(R.id.questionPromptHint);
        modeBadgeText = findViewById(R.id.modeBadgeText);
        streakText = findViewById(R.id.streakText);
        optionsContainer = findViewById(R.id.optionsContainer);
        scoreText = findViewById(R.id.scoreText);
        timerText = findViewById(R.id.timerText);
        timerProgressBar = findViewById(R.id.timerProgressBar);
        pauseMenuContainer = findViewById(R.id.pauseMenuContainer);
        ImageButton pauseButton = findViewById(R.id.pauseButton);
        emojiGrid = findViewById(R.id.emojiGrid);

        // Set up timer progress bar
        timerProgressBar.setMax(TIMER_DURATION);
        timerProgressBar.setProgress(TIMER_DURATION);
        updateTimerText(TIMER_DURATION);

        // Set up pause button with direct click listener
        pauseButton.setOnClickListener(v -> {
            if (!isGameOver) {
                togglePause();
            }
        });

        // Initialize pause menu
        initializePauseMenu();

        // Get game mode and difficulty with safe fallback
        gameMode = getIntent().getStringExtra("GAME_MODE");
        if (gameMode == null) {
            gameMode = "COUNTING";
        }
        isHardMode = getIntent().getBooleanExtra("IS_HARD_MODE", false);

        // Set title and HUD mode badge based on game mode
        String title;
        switch (gameMode) {
            case "RECOGNITION":
                title = getString(R.string.mode_recognition_title);
                break;
            case "MISSING":
                title = getString(R.string.mode_missing_title);
                break;
            case "COUNTING":
            default:
                title = getString(R.string.mode_counting_title);
                break;
        }
        setTitle(title);
        if (modeBadgeText != null) {
            String diffLabel = getString(isHardMode
                    ? R.string.difficulty_hard_short
                    : R.string.difficulty_easy_short);
            modeBadgeText.setText(getString(R.string.mode_badge_format, title, diffLabel));
        }

        // Initialize sound players
        initializeSoundPlayers();

        // Set up modern back press handling
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isGameOver) {
                    togglePause();
                } else {
                    finish();
                }
            }
        });

        // Start the game
        startNewGame();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
    }

    private void hideSystemUI() {
        // Use modern WindowInsetsController API for all versions (backward compatible)
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    private void initializeSoundPlayers() {
        try {
            correctSoundPlayer = MediaPlayer.create(this, R.raw.correct_answer);
            if (correctSoundPlayer != null) {
                correctSoundPlayer.setVolume(0.5f, 0.5f);
            }

            wrongSoundPlayer = MediaPlayer.create(this, R.raw.wrong_answer);
            if (wrongSoundPlayer != null) {
                wrongSoundPlayer.setVolume(0.5f, 0.5f);
            }
        } catch (Exception e) {
            android.util.Log.e("GameActivity", "Error initializing sound players: " + e.getMessage());
        }
    }

    private void initializePauseMenu() {
        pauseMenuView = LayoutInflater.from(this).inflate(R.layout.pause_menu_layout, pauseMenuContainer, false);
        if (pauseMenuContainer == null) {
            android.util.Log.e("GameActivity", "pauseMenuContainer is null!");
            return;
        }

        pauseMenuContainer.removeAllViews();
        pauseMenuContainer.addView(pauseMenuView);
        pauseMenuContainer.setVisibility(View.GONE);

        Button resumeButton = pauseMenuView.findViewById(R.id.resumeButton);
        Button restartButton = pauseMenuView.findViewById(R.id.restartButton);
        Button mainMenuButton = pauseMenuView.findViewById(R.id.mainMenuButton);

        if (resumeButton == null || restartButton == null || mainMenuButton == null) {
            android.util.Log.e("GameActivity", "One or more pause menu buttons are null!");
            return;
        }

        resumeButton.setOnClickListener(v -> togglePause());

        restartButton.setOnClickListener(v -> {
            isPaused = false;
            pauseMenuView.animate().cancel();
            pauseMenuContainer.setVisibility(View.GONE);
            startNewGame();
        });

        mainMenuButton.setOnClickListener(v -> finish());
    }

    private void cancelPendingNextQuestion() {
        if (pendingNextQuestionRunnable != null && optionsContainer != null) {
            optionsContainer.removeCallbacks(pendingNextQuestionRunnable);
            pendingNextQuestionRunnable = null;
        }
        isAwaitingNextQuestion = false;
    }

    private void startTimer(long duration) {
        if (timer != null) {
            timer.cancel();
        }

        timerProgressBar.setMax(currentTimerDuration);
        timer = new CountDownTimer(duration, TIMER_UPDATE_INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeRemaining = millisUntilFinished;
                timerProgressBar.setProgress((int) millisUntilFinished);
                updateTimerText(millisUntilFinished);

                if (timerProgressBar.getMax() != currentTimerDuration) {
                    timerProgressBar.setMax(currentTimerDuration);
                }
            }

            @Override
            public void onFinish() {
                timeRemaining = 0;
                timerProgressBar.setProgress(0);
                updateTimerText(0);
                cancelPendingNextQuestion();
                if (!isFinishing() && !isDestroyed()) {
                    showGameOverDialog();
                }
            }
        }.start();
    }

    private void updateTimerText(long millisRemaining) {
        if (timerText == null) return;
        int seconds = (int) Math.max(0, Math.ceil(millisRemaining / 1000.0));
        timerText.setText(getString(R.string.timer_seconds_format, seconds));
        int colorRes = seconds <= 8 ? R.color.timer_urgent : R.color.text_secondary;
        timerText.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private void startNewGame() {
        cancelPendingNextQuestion();
        isGameOver = false;
        isPaused = false;

        // Reset score and questions
        currentScore = 0;
        totalQuestions = 0;
        questionsAnswered = 0;
        consecutiveCorrectAnswers = 0;
        currentTimerDuration = TIMER_DURATION;

        // Start timer with initial duration
        timeRemaining = currentTimerDuration;
        timerProgressBar.setMax(currentTimerDuration);
        timerProgressBar.setProgress(currentTimerDuration);
        updateTimerText(timeRemaining);
        startTimer(timeRemaining);

        // Generate first question (also updates HUD score and streak)
        generateQuestion();
    }

    private void showGameOverDialog() {
        isGameOver = true;
        if (timer != null) {
            timer.cancel();
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.game_over_dialog, null);

        TextView dialogScoreText = dialogView.findViewById(R.id.scoreText);
        TextView accuracyBadgeText = dialogView.findViewById(R.id.accuracyBadgeText);
        TextView emojiReaction = dialogView.findViewById(R.id.emojiReaction);
        Button playAgainButton = dialogView.findViewById(R.id.playAgainButton);
        Button mainMenuButton = dialogView.findViewById(R.id.mainMenuButton);

        int attempted = questionsAnswered;
        int scorePercentage = attempted > 0 ? Math.round((float) currentScore / attempted * 100f) : 0;

        dialogScoreText.setText(getString(R.string.game_over_score_format, currentScore, attempted));
        if (accuracyBadgeText != null) {
            accuracyBadgeText.setText(getString(R.string.game_over_accuracy_format, scorePercentage));
        }

        String emoji;
        if (scorePercentage >= 80 && attempted > 0) {
            emoji = "🌟";
        } else if (scorePercentage >= 60 && attempted > 0) {
            emoji = "😊";
        } else if (scorePercentage >= 40 && attempted > 0) {
            emoji = "🙂";
        } else {
            emoji = "🌱";
        }
        emojiReaction.setText(emoji);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        playAgainButton.setOnClickListener(v -> {
            dialog.dismiss();
            startNewGame();
        });

        mainMenuButton.setOnClickListener(v -> {
            dialog.dismiss();
            finish();
        });

        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();

        // Constrain dialog width neatly across phone and tablet screens
        if (dialog.getWindow() != null) {
            int dialogWidth = getResources().getDimensionPixelSize(R.dimen.modal_card_width);
            dialog.getWindow().setLayout(dialogWidth, LinearLayout.LayoutParams.WRAP_CONTENT);
        }

        // Animate views
        dialogView.setAlpha(0f);
        dialogView.animate().alpha(1f).setDuration(260).start();

        dialogScoreText.setTranslationY(36f);
        dialogScoreText.setAlpha(0f);
        dialogScoreText.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(420)
                .setStartDelay(160)
                .start();

        emojiReaction.setScaleX(0f);
        emojiReaction.setScaleY(0f);
        emojiReaction.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(450)
                .setStartDelay(280)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .start();
    }

    private void generateQuestion() {
        isAwaitingNextQuestion = false;
        totalQuestions++;
        optionsContainer.removeAllViews();
        currentOptionButtons.clear();

        switch (gameMode) {
            case "RECOGNITION":
                generateRecognitionQuestion();
                break;
            case "MISSING":
                generateMissingNumberQuestion();
                break;
            case "COUNTING":
            default:
                generateCountingQuestion();
                break;
        }

        updateScore();
    }

    private void generateCountingQuestion() {
        int count = isHardMode ? random.nextInt(15) + 5 : random.nextInt(5) + 1;

        if (questionPromptHint != null) {
            questionPromptHint.setVisibility(View.GONE);
        }
        questionText.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.question_text_size));
        questionText.setText(R.string.prompt_counting);
        correctAnswer = String.valueOf(count);

        // Show and populate emoji grid
        emojiGrid.setVisibility(View.VISIBLE);
        emojiGrid.removeAllViews();

        String selectedEmoji = EMOJIS[random.nextInt(EMOJIS.length)];
        int maxColumns = 5;
        int rows = (count + maxColumns - 1) / maxColumns;
        emojiGrid.setRowCount(rows);
        emojiGrid.setColumnCount(Math.min(count, maxColumns));

        float emojiTextSizePx = getResources().getDimension(R.dimen.emoji_text_size);
        int emojiMarginPx = getResources().getDimensionPixelSize(R.dimen.emoji_margin);

        for (int i = 0; i < count; i++) {
            TextView emojiView = new TextView(this);
            emojiView.setText(selectedEmoji);
            emojiView.setTextSize(TypedValue.COMPLEX_UNIT_PX, emojiTextSizePx);
            emojiView.setGravity(Gravity.CENTER);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = GridLayout.LayoutParams.WRAP_CONTENT;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(emojiMarginPx, emojiMarginPx, emojiMarginPx, emojiMarginPx);

            int row = i / maxColumns;
            int col = i % maxColumns;
            params.rowSpec = GridLayout.spec(row);
            params.columnSpec = GridLayout.spec(col);
            params.setGravity(Gravity.CENTER);

            emojiView.setLayoutParams(params);

            emojiView.setAlpha(0f);
            emojiView.animate()
                    .alpha(1f)
                    .setDuration(260)
                    .setStartDelay(i * 65L)
                    .start();

            emojiGrid.addView(emojiView);
        }

        List<Integer> options = generateOptions(count, isHardMode ? 20 : 10);
        List<String> labels = new ArrayList<>();
        for (Integer option : options) {
            labels.add(String.valueOf(option));
        }
        populateOptions(labels, labels, true);
    }

    private void generateRecognitionQuestion() {
        int number = isHardMode ? random.nextInt(100) : random.nextInt(11);

        emojiGrid.setVisibility(View.GONE);
        emojiGrid.removeAllViews();

        if (questionPromptHint != null) {
            questionPromptHint.setText(R.string.prompt_recognition_hint);
            questionPromptHint.setVisibility(View.VISIBLE);
        }
        questionText.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.question_hero_text_size));
        questionText.setText(String.valueOf(number));
        correctAnswer = convertNumberToWords(number);

        List<String> options = new ArrayList<>();
        options.add(correctAnswer);

        while (options.size() < 4) {
            int wrongNumber = isHardMode ? random.nextInt(100) : random.nextInt(11);
            String wrongWord = convertNumberToWords(wrongNumber);
            if (!options.contains(wrongWord) && !wrongWord.equals(correctAnswer)) {
                options.add(wrongWord);
            }
        }

        Collections.shuffle(options);

        List<String> displayLabels = new ArrayList<>();
        for (String option : options) {
            displayLabels.add(formatWordLabel(option));
        }

        // Use 2x2 grid on tablet; full-width stacked buttons on phones so long hyphenated words stay legible
        boolean isTablet = getResources().getBoolean(R.bool.isTablet);
        populateOptions(displayLabels, options, isTablet);
    }

    private void generateMissingNumberQuestion() {
        int start = isHardMode ? random.nextInt(50) : random.nextInt(5);
        int step = isHardMode ? random.nextInt(5) + 1 : 1;
        int length = 5;
        int missingIndex = random.nextInt(length);

        emojiGrid.setVisibility(View.GONE);
        emojiGrid.removeAllViews();

        StringBuilder sequenceLine = new StringBuilder();
        List<Integer> sequence = new ArrayList<>();

        for (int i = 0; i < length; i++) {
            int num = start + (i * step);
            if (i > 0) {
                sequenceLine.append("   ");
            }
            if (i == missingIndex) {
                sequenceLine.append("?");
            } else {
                sequenceLine.append(num);
            }
            sequence.add(num);
        }

        if (questionPromptHint != null) {
            questionPromptHint.setText(R.string.prompt_missing);
            questionPromptHint.setVisibility(View.VISIBLE);
        }
        questionText.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                getResources().getDimension(R.dimen.question_sequence_text_size));
        questionText.setText(sequenceLine.toString());

        int correctNum = sequence.get(missingIndex);
        correctAnswer = String.valueOf(correctNum);

        List<Integer> options = generateOptions(correctNum, isHardMode ? 99 : 10);
        List<String> labels = new ArrayList<>();
        for (Integer option : options) {
            labels.add(String.valueOf(option));
        }
        populateOptions(labels, labels, true);
    }

    private String formatWordLabel(String word) {
        if (word == null || word.isEmpty()) return "";
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private List<Integer> generateOptions(int correctAnswer, int maxNumber) {
        List<Integer> options = new ArrayList<>();
        options.add(correctAnswer);

        while (options.size() < 4) {
            int option = random.nextInt(maxNumber + 1);
            if (!options.contains(option)) {
                options.add(option);
            }
        }

        Collections.shuffle(options);
        return options;
    }

    private String convertNumberToWords(int number) {
        if (number <= 10) {
            return NUMBER_WORDS[number];
        }

        if (number < 20) {
            String[] teens = {"eleven", "twelve", "thirteen", "fourteen", "fifteen",
                    "sixteen", "seventeen", "eighteen", "nineteen"};
            return teens[number - 11];
        }

        String[] tens = {"twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
        int tensDigit = number / 10;
        int onesDigit = number % 10;

        if (onesDigit == 0) {
            return tens[tensDigit - 2];
        } else {
            return tens[tensDigit - 2] + "-" + NUMBER_WORDS[onesDigit];
        }
    }

    private void populateOptions(List<String> labels, List<String> values, boolean useTwoColumnGrid) {
        optionsContainer.removeAllViews();
        optionsContainer.setOrientation(LinearLayout.VERTICAL);
        currentOptionButtons.clear();

        int spacingPx = getResources().getDimensionPixelSize(R.dimen.answer_button_spacing);
        boolean isLandscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        boolean gridMode = useTwoColumnGrid || isLandscape;

        if (gridMode && labels.size() == 4) {
            for (int row = 0; row < 2; row++) {
                LinearLayout rowLayout = new LinearLayout(this);
                rowLayout.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                if (row == 0) {
                    rowParams.bottomMargin = spacingPx;
                }
                rowLayout.setLayoutParams(rowParams);

                for (int col = 0; col < 2; col++) {
                    int index = row * 2 + col;
                    Button button = createOptionButton(labels.get(index), values.get(index));
                    LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                    );
                    if (col == 0) {
                        btnParams.setMarginEnd(spacingPx / 2);
                    } else {
                        btnParams.setMarginStart(spacingPx / 2);
                    }
                    button.setLayoutParams(btnParams);
                    rowLayout.addView(button);
                    currentOptionButtons.add(button);
                }
                optionsContainer.addView(rowLayout);
            }
        } else {
            for (int i = 0; i < labels.size(); i++) {
                Button button = createOptionButton(labels.get(i), values.get(i));
                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                if (i < labels.size() - 1) {
                    btnParams.bottomMargin = spacingPx;
                }
                button.setLayoutParams(btnParams);
                optionsContainer.addView(button);
                currentOptionButtons.add(button);
            }
        }
    }

    private Button createOptionButton(String text, String value) {
        Button button = (Button) LayoutInflater.from(this)
                .inflate(R.layout.item_answer_option, optionsContainer, false);
        button.setText(text);
        button.setOnClickListener(v -> checkAnswer(button, value));
        return button;
    }

    private void setOptionButtonsEnabled(boolean enabled) {
        optionsContainer.setEnabled(enabled);
        for (Button button : currentOptionButtons) {
            if (button != null) {
                button.setEnabled(enabled);
            }
        }
    }

    private void checkAnswer(Button selectedButton, String selectedAnswer) {
        try {
            if (selectedButton == null || !selectedButton.isEnabled() || isPaused || isGameOver) {
                return;
            }

            // Disable all buttons immediately to prevent multiple answers
            setOptionButtonsEnabled(false);
            isAwaitingNextQuestion = true;
            questionsAnswered++;

            boolean isCorrect = selectedAnswer.equalsIgnoreCase(correctAnswer);

            // Vibrator service for haptic feedback on wrong answer
            try {
                if (!isCorrect) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        VibratorManager vibratorManager = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                        if (vibratorManager != null) {
                            Vibrator vibrator = vibratorManager.getDefaultVibrator();
                            if (vibrator.hasVibrator()) {
                                long[] pattern = {0, 50, 50, 50};
                                VibrationEffect effect = VibrationEffect.createWaveform(pattern, -1);
                                vibrator.vibrate(effect);
                            }
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                        if (vibrator != null && vibrator.hasVibrator()) {
                            long[] pattern = {0, 50, 50, 50};
                            VibrationEffect effect = VibrationEffect.createWaveform(pattern, -1);
                            vibrator.vibrate(effect);
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore vibration errors
            }

            // Play sound effects
            playAnswerSound(isCorrect);

            if (!isFinishing() && !isDestroyed()) {
                if (isCorrect) {
                    currentScore++;
                    consecutiveCorrectAnswers++;

                    if (consecutiveCorrectAnswers % CORRECT_ANSWERS_THRESHOLD == 0
                            && currentTimerDuration > MIN_TIMER_DURATION) {
                        reduceTimerDuration();
                    } else {
                        resetTimer();
                    }

                    selectedButton.setBackgroundResource(R.drawable.correct_answer_background);
                    selectedButton.setTextColor(ContextCompat.getColor(this, R.color.white));

                    // Celebrate with emoji bounce animation
                    if (emojiGrid != null && emojiGrid.getVisibility() == View.VISIBLE) {
                        for (int i = 0; i < emojiGrid.getChildCount(); i++) {
                            View emoji = emojiGrid.getChildAt(i);
                            if (emoji != null) {
                                emoji.animate()
                                    .scaleX(1.2f)
                                    .scaleY(1.2f)
                                    .setDuration(180)
                                    .withEndAction(() -> emoji.animate()
                                        .scaleX(1f)
                                        .scaleY(1f)
                                        .setDuration(180)
                                        .start())
                                    .setStartDelay(i * 40L)
                                    .start();
                            }
                        }
                    }
                } else {
                    consecutiveCorrectAnswers = 0;

                    selectedButton.setBackgroundResource(R.drawable.wrong_answer_background);
                    selectedButton.setTextColor(ContextCompat.getColor(this, R.color.white));

                    android.view.animation.Animation shake = new android.view.animation.TranslateAnimation(0, 10, 0, 0);
                    shake.setDuration(50);
                    shake.setRepeatCount(3);
                    shake.setRepeatMode(android.view.animation.Animation.REVERSE);
                    selectedButton.startAnimation(shake);
                }

                updateScore();

                // Wait briefly to show feedback before advancing to next question
                cancelPendingNextQuestion();
                isAwaitingNextQuestion = true;
                pendingNextQuestionRunnable = () -> {
                    pendingNextQuestionRunnable = null;
                    if (!isFinishing() && !isDestroyed() && !isPaused && !isGameOver) {
                        generateQuestion();
                    }
                };
                optionsContainer.postDelayed(pendingNextQuestionRunnable, 1200);
            }
        } catch (Exception e) {
            if (!isFinishing() && !isDestroyed()) {
                generateQuestion();
            }
        }
    }

    private void playAnswerSound(boolean isCorrect) {
        try {
            if (isCorrect) {
                if (correctSoundPlayer != null) {
                    if (correctSoundPlayer.isPlaying()) {
                        correctSoundPlayer.seekTo(0);
                    }
                    correctSoundPlayer.start();
                }
            } else {
                if (wrongSoundPlayer != null) {
                    if (wrongSoundPlayer.isPlaying()) {
                        wrongSoundPlayer.seekTo(0);
                    }
                    wrongSoundPlayer.start();
                }
            }
        } catch (Exception e) {
            android.util.Log.e("GameActivity", "Error playing sound: " + e.getMessage());
        }
    }

    private void resetTimer() {
        if (timer != null) {
            timer.cancel();
        }
        timeRemaining = currentTimerDuration;
        startTimer(timeRemaining);
    }

    private void reduceTimerDuration() {
        int newDuration = currentTimerDuration - TIME_REDUCTION;
        currentTimerDuration = Math.max(newDuration, MIN_TIMER_DURATION);

        timerProgressBar.setMax(currentTimerDuration);
        timeRemaining = currentTimerDuration;
        startTimer(timeRemaining);

        showSpeedUpAnimation();
    }

    private void showSpeedUpAnimation() {
        TextView speedUpText = new TextView(this);
        speedUpText.setText(R.string.speed_up_banner);
        speedUpText.setTextSize(24);
        speedUpText.setTextColor(ContextCompat.getColor(this, R.color.streak_text));
        speedUpText.setBackgroundResource(R.drawable.bg_streak_pill);
        int padH = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 20, getResources().getDisplayMetrics());
        int padV = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10, getResources().getDisplayMetrics());
        speedUpText.setPadding(padH, padV, padH, padV);
        speedUpText.setTypeface(null, android.graphics.Typeface.BOLD);
        speedUpText.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.CENTER;

        FrameLayout rootView = findViewById(android.R.id.content);
        rootView.addView(speedUpText, params);

        speedUpText.setAlpha(0f);
        speedUpText.setScaleX(0.6f);
        speedUpText.setScaleY(0.6f);

        speedUpText.animate()
            .alpha(1f)
            .scaleX(1.1f)
            .scaleY(1.1f)
            .setDuration(260)
            .withEndAction(() ->
                speedUpText.animate()
                    .alpha(0f)
                    .scaleX(0.8f)
                    .scaleY(0.8f)
                    .setDuration(300)
                    .setStartDelay(350)
                    .withEndAction(() -> rootView.removeView(speedUpText))
                    .start()
            )
            .start();
    }

    private void updateScore() {
        scoreText.setText(getString(R.string.score_format, currentScore, questionsAnswered));
        if (streakText != null) {
            streakText.setText(getString(R.string.streak_format, consecutiveCorrectAnswers));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelPendingNextQuestion();
        if (timer != null) {
            timer.cancel();
        }

        if (correctSoundPlayer != null) {
            try {
                if (correctSoundPlayer.isPlaying()) {
                    correctSoundPlayer.stop();
                }
                correctSoundPlayer.release();
                correctSoundPlayer = null;
            } catch (Exception e) {
                android.util.Log.e("GameActivity", "Error releasing correct sound player: " + e.getMessage());
            }
        }

        if (wrongSoundPlayer != null) {
            try {
                if (wrongSoundPlayer.isPlaying()) {
                    wrongSoundPlayer.stop();
                }
                wrongSoundPlayer.release();
                wrongSoundPlayer = null;
            } catch (Exception e) {
                android.util.Log.e("GameActivity", "Error releasing wrong sound player: " + e.getMessage());
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAllSounds();

        if (!isPaused && !isGameOver && !isFinishing()) {
            togglePause();
        }
    }

    private void stopAllSounds() {
        try {
            if (correctSoundPlayer != null && correctSoundPlayer.isPlaying()) {
                correctSoundPlayer.pause();
                correctSoundPlayer.seekTo(0);
            }
            if (wrongSoundPlayer != null && wrongSoundPlayer.isPlaying()) {
                wrongSoundPlayer.pause();
                wrongSoundPlayer.seekTo(0);
            }
        } catch (Exception e) {
            android.util.Log.e("GameActivity", "Error stopping sounds: " + e.getMessage());
        }
    }

    private void togglePause() {
        if (isGameOver) return;

        isPaused = !isPaused;
        pauseMenuView.animate().cancel();

        if (isPaused) {
            if (timer != null) {
                timer.cancel();
            }
            boolean wasWaitingForNext = isAwaitingNextQuestion;
            cancelPendingNextQuestion();
            isAwaitingNextQuestion = wasWaitingForNext;

            pauseMenuContainer.setVisibility(View.VISIBLE);
            pauseMenuView.setAlpha(0f);
            pauseMenuView.animate()
                .alpha(1f)
                .setDuration(240)
                .start();

            setOptionButtonsEnabled(false);
            if (emojiGrid != null) {
                emojiGrid.setEnabled(false);
            }
        } else {
            pauseMenuView.animate()
                .alpha(0f)
                .setDuration(220)
                .withEndAction(() -> {
                    if (isPaused || isGameOver) return;
                    pauseMenuContainer.setVisibility(View.GONE);

                    if (emojiGrid != null) {
                        emojiGrid.setEnabled(true);
                    }

                    if (isAwaitingNextQuestion) {
                        generateQuestion();
                    } else {
                        setOptionButtonsEnabled(true);
                    }

                    startTimer(timeRemaining);
                })
                .start();
        }
    }
}
