package my.edu.utar.individualasm;

import android.app.AlertDialog;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.GridLayout;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.view.WindowManager;

public class GameActivity extends AppCompatActivity {
    private TextView questionText;
    private LinearLayout optionsContainer;
    private TextView scoreText;
    private TextView timerText;
    private ProgressBar timerProgressBar;
    private ImageView[] objectImages;
    private int currentScore = 0;
    private int totalQuestions = 0;
    private String gameMode;
    private boolean isHardMode;
    private Random random = new Random();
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
    private long timeRemaining = TIMER_DURATION;
    private static final int REWARD_TIME = 5000; // 5 seconds in milliseconds
    private static final int MAX_TIME = 60000; // Maximum time limit of 60 seconds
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
        
        // Hide status bar and make app fullscreen
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        
        // Hide navigation bar and make the app truly immersive
        hideSystemUI();
        
        setContentView(R.layout.activity_game);

        // Initialize views
        questionText = findViewById(R.id.questionText);
        optionsContainer = findViewById(R.id.optionsContainer);
        scoreText = findViewById(R.id.scoreText);
        timerProgressBar = findViewById(R.id.timerProgressBar);
        pauseMenuContainer = findViewById(R.id.pauseMenuContainer);
        ImageButton pauseButton = findViewById(R.id.pauseButton);
        emojiGrid = findViewById(R.id.emojiGrid);

        // Set up timer progress bar
        timerProgressBar.setMax(TIMER_DURATION);
        timerProgressBar.setProgress(TIMER_DURATION);

        // Set up pause button with direct click listener
        pauseButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                android.util.Log.d("GameActivity", "Pause button clicked");
                togglePause();
            }
        });

        // Initialize pause menu
        initializePauseMenu();

        // Get game mode and difficulty
        gameMode = getIntent().getStringExtra("GAME_MODE");
        isHardMode = getIntent().getBooleanExtra("IS_HARD_MODE", false);

        // Set title based on game mode
        String title = "";
        switch (gameMode) {
            case "COUNTING":
                title = "Counting Fun";
                break;
            case "RECOGNITION":
                title = "Number Words";
                break;
            case "MISSING":
                title = "Missing Numbers";
                break;
        }
        setTitle(title);

        // Initialize sound players
        initializeSoundPlayers();

        // Set up modern back press handling
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isPaused) {
                    togglePause();
                } else {
                    togglePause();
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
        // Re-hide system UI when resuming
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
            // Initialize correct answer sound
            correctSoundPlayer = MediaPlayer.create(this, R.raw.correct_answer);
            if (correctSoundPlayer != null) {
                correctSoundPlayer.setVolume(0.5f, 0.5f); // Set moderate volume
            }
            
            // Initialize wrong answer sound
            wrongSoundPlayer = MediaPlayer.create(this, R.raw.wrong_answer);
            if (wrongSoundPlayer != null) {
                wrongSoundPlayer.setVolume(0.5f, 0.5f); // Set moderate volume
            }
        } catch (Exception e) {
            android.util.Log.e("GameActivity", "Error initializing sound players: " + e.getMessage());
            // Continue without sound if there's an error
        }
    }

    private void initializePauseMenu() {
        android.util.Log.d("GameActivity", "Initializing pause menu");
        // Inflate pause menu layout
        pauseMenuView = LayoutInflater.from(this).inflate(R.layout.pause_menu_layout, null);
        pauseMenuContainer = findViewById(R.id.pauseMenuContainer);
        
        // Ensure we have the container
        if (pauseMenuContainer == null) {
            android.util.Log.e("GameActivity", "pauseMenuContainer is null!");
            return;
        }
        
        pauseMenuContainer.removeAllViews(); // Clear any existing views
        pauseMenuContainer.addView(pauseMenuView);
        pauseMenuContainer.setVisibility(View.GONE);

        // Set up pause menu buttons
        Button resumeButton = pauseMenuView.findViewById(R.id.resumeButton);
        Button restartButton = pauseMenuView.findViewById(R.id.restartButton);
        Button mainMenuButton = pauseMenuView.findViewById(R.id.mainMenuButton);

        if (resumeButton == null || restartButton == null || mainMenuButton == null) {
            android.util.Log.e("GameActivity", "One or more pause menu buttons are null!");
            return;
        }

        resumeButton.setOnClickListener(v -> {
            android.util.Log.d("GameActivity", "Resume button clicked");
            togglePause();
        });
        
        restartButton.setOnClickListener(v -> {
            android.util.Log.d("GameActivity", "Restart button clicked");
            togglePause();
            startNewGame();
        });
        
        mainMenuButton.setOnClickListener(v -> {
            android.util.Log.d("GameActivity", "Main menu button clicked");
            finish();
        });
    }

    private void startTimer() {
        startTimer(TIMER_DURATION);
    }

    private void startTimer(long duration) {
        if (timer != null) {
            timer.cancel();
        }

        timer = new CountDownTimer(duration, TIMER_UPDATE_INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeRemaining = millisUntilFinished;
                timerProgressBar.setProgress((int) millisUntilFinished);
                
                // Update progress bar max value if timer duration changes
                if (timerProgressBar.getMax() != currentTimerDuration) {
                    timerProgressBar.setMax(currentTimerDuration);
                }
            }

            @Override
            public void onFinish() {
                timerProgressBar.setProgress(0);
                showGameOverDialog();
            }
        }.start();
    }

    private void startNewGame() {
        // Reset score and questions
        currentScore = 0;
        totalQuestions = 0;
        consecutiveCorrectAnswers = 0;
        currentTimerDuration = TIMER_DURATION;
        updateScore();

        // Start timer with initial duration
        timeRemaining = currentTimerDuration;
        startTimer(timeRemaining);

        // Generate first question
        generateQuestion();
    }

    private void showGameOverDialog() {
        // Inflate custom layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.game_over_dialog, null);
        
        // Get references to views
        TextView scoreText = dialogView.findViewById(R.id.scoreText);
        TextView emojiReaction = dialogView.findViewById(R.id.emojiReaction);
        Button playAgainButton = dialogView.findViewById(R.id.playAgainButton);
        Button mainMenuButton = dialogView.findViewById(R.id.mainMenuButton);
        
        // Calculate score percentage, handling the case when no questions were answered
        int questionsAttempted = Math.max(1, totalQuestions - 1); // Ensure we don't divide by zero
        float scorePercentage = (float) currentScore / questionsAttempted * 100;
        
        // Set score text with animation
        String scoreString = String.format("Score: %d/%d (%.0f%%)", currentScore, totalQuestions - 1, scorePercentage);
        scoreText.setText(scoreString);
        
        // Set emoji reaction based on score
        String emoji;
        if (scorePercentage >= 80) {
            emoji = "🌟"; // Excellent
        } else if (scorePercentage >= 60) {
            emoji = "😊"; // Good
        } else if (scorePercentage >= 40) {
            emoji = "🙂"; // Fair
        } else {
            emoji = "🌱"; // Keep growing
        }
        emojiReaction.setText(emoji);
        
        // Create and show dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        
        // Set button click listeners
        playAgainButton.setOnClickListener(v -> {
            dialog.dismiss();
            startNewGame();
        });
        
        mainMenuButton.setOnClickListener(v -> {
            dialog.dismiss();
            finish();
        });
        
        // Show dialog with animation
        dialog.show();
        
        // Animate views
        dialogView.setAlpha(0f);
        dialogView.animate().alpha(1f).setDuration(300).start();
        
        scoreText.setTranslationY(50f);
        scoreText.setAlpha(0f);
        scoreText.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(500)
                .setStartDelay(200)
                .start();
        
        emojiReaction.setScaleX(0f);
        emojiReaction.setScaleY(0f);
        emojiReaction.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(500)
                .setStartDelay(400)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .start();
        
        // Prevent dialog from being dismissed by back button or outside touch
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
    }

    private void generateQuestion() {
        totalQuestions++;
        optionsContainer.removeAllViews();

        switch (gameMode) {
            case "COUNTING":
                generateCountingQuestion();
                break;
            case "RECOGNITION":
                generateRecognitionQuestion();
                break;
            case "MISSING":
                generateMissingNumberQuestion();
                break;
        }

        updateScore();
    }

    private void generateCountingQuestion() {
        int count = isHardMode ? random.nextInt(15) + 5 : random.nextInt(5) + 1;
        questionText.setText("How many emojis do you see?");
        correctAnswer = String.valueOf(count);

        // Clear previous emojis
        emojiGrid.removeAllViews();

        // Select a random emoji for this question
        String selectedEmoji = EMOJIS[random.nextInt(EMOJIS.length)];

        // Calculate grid dimensions
        int maxColumns = 5;
        
        int rows = (count + maxColumns - 1) / maxColumns;
        emojiGrid.setRowCount(rows);
        emojiGrid.setColumnCount(maxColumns);

        // Add emojis to grid
        for (int i = 0; i < count; i++) {
            TextView emojiView = new TextView(this);
            emojiView.setText(selectedEmoji);
            emojiView.setTextSize(36);
            emojiView.setGravity(Gravity.CENTER);
            
            // Create layout parameters for the emoji
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = GridLayout.LayoutParams.WRAP_CONTENT;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(8, 8, 8, 8);
            
            // Make emojis appear in random positions within the grid
            int row = i / maxColumns;
            int col = i % maxColumns;
            params.rowSpec = GridLayout.spec(row);
            params.columnSpec = GridLayout.spec(col);
            params.setGravity(Gravity.CENTER);
            
            emojiView.setLayoutParams(params);
            
            // Add animation effect
            emojiView.setAlpha(0f);
            emojiView.animate()
                    .alpha(1f)
                    .setDuration(300)
                    .setStartDelay(i * 100)
                    .start();
            
            emojiGrid.addView(emojiView);
        }

        List<Integer> options = generateOptions(count, isHardMode ? 20 : 10);
        for (Integer option : options) {
            addOptionButton(String.valueOf(option), String.valueOf(option));
        }
    }

    private void generateRecognitionQuestion() {
        // Generate a random number based on difficulty
        int number = isHardMode ? random.nextInt(100) : random.nextInt(11);
        questionText.setText(String.valueOf(number));
        correctAnswer = convertNumberToWords(number);

        // Create list of 4 unique options
        List<String> options = new ArrayList<>();
        options.add(correctAnswer); // Add correct answer

        // Add wrong options until we have 4 total options
        while (options.size() < 4) {
            int wrongNumber = isHardMode ? random.nextInt(100) : random.nextInt(11);
            String wrongWord = convertNumberToWords(wrongNumber);
            if (!options.contains(wrongWord) && !wrongWord.equals(correctAnswer)) {
                options.add(wrongWord);
            }
        }

        // Shuffle the options
        Collections.shuffle(options);

        // Clear previous options
        optionsContainer.removeAllViews();

        // Set container orientation to vertical for phone layout
        optionsContainer.setOrientation(LinearLayout.VERTICAL);

        // Add the options
        for (String option : options) {
            addOptionButton(option.toUpperCase(), option);
        }
    }

    private void generateMissingNumberQuestion() {
        int start = isHardMode ? random.nextInt(50) : random.nextInt(5);
        int step = isHardMode ? random.nextInt(5) + 1 : 1;
        int length = 5;
        int missingIndex = random.nextInt(length);

        StringBuilder question = new StringBuilder("What number is missing?\n");
        List<Integer> sequence = new ArrayList<>();
        
        for (int i = 0; i < length; i++) {
            int num = start + (i * step);
            if (i == missingIndex) {
                question.append("__ ");
            } else {
                question.append(num).append(" ");
            }
            sequence.add(num);
        }

        questionText.setText(question.toString());
        int correctNum = sequence.get(missingIndex);
        correctAnswer = String.valueOf(correctNum);

        // Check if we're on a tablet
        boolean isTablet = getResources().getBoolean(R.bool.isTablet);
        
        // Set container orientation based on device
        optionsContainer.setOrientation(isTablet ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        List<Integer> options = generateOptions(correctNum, isHardMode ? 99 : 10);
        for (Integer option : options) {
            addOptionButton(String.valueOf(option), String.valueOf(option));
        }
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

    private List<String> generateWordOptions(int number) {
        List<String> options = new ArrayList<>();
        options.add(convertNumberToWords(number)); // Add correct answer

        // Add wrong options until we have 4 total options
        while (options.size() < 4) {
            int wrongNumber = isHardMode ? random.nextInt(100) : random.nextInt(11);
            String wrongWord = convertNumberToWords(wrongNumber);
            if (!options.contains(wrongWord)) {
                options.add(wrongWord);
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

    private void addOptionButton(String text, String value) {
        Button button = new Button(this);
        button.setText(text);
        
        // Phone-specific button styling
        button.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        button.setPadding(20, 20, 20, 20);
        button.setOnClickListener(v -> checkAnswer(value));
        optionsContainer.addView(button);
    }

    private void checkAnswer(String selectedAnswer) {
        try {
            // Get the clicked button
            Button selectedButton = null;
            for (int i = 0; i < optionsContainer.getChildCount(); i++) {
                View child = optionsContainer.getChildAt(i);
                if (child instanceof Button && child.isEnabled()) {
                    Button button = (Button) child;
                    if (button.getText().toString().equalsIgnoreCase(selectedAnswer)) {
                        selectedButton = button;
                        break;
                    }
                }
            }

            if (selectedButton == null) return;

            // Disable all buttons to prevent multiple answers
            for (int i = 0; i < optionsContainer.getChildCount(); i++) {
                View view = optionsContainer.getChildAt(i);
                if (view != null) {
                    view.setEnabled(false);
                }
            }

            boolean isCorrect = selectedAnswer.equalsIgnoreCase(correctAnswer);
            
            // Vibrator service for haptic feedback
            try {
                if (!isCorrect) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        // For Android 12 (API 31) and above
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
                        // For Android 8.0 (API 26) to Android 11
                        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                        if (vibrator != null && vibrator.hasVibrator()) {
                            long[] pattern = {0, 50, 50, 50};
                            VibrationEffect effect = VibrationEffect.createWaveform(pattern, -1);
                            vibrator.vibrate(effect);
                        }
                    }
                    // For API 24-25: No vibration to avoid deprecated API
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
                    
                    // Check if we need to reduce timer duration
                    if (consecutiveCorrectAnswers % CORRECT_ANSWERS_THRESHOLD == 0) {
                        reduceTimerDuration();
                    }
                    
                    // Reset timer to current time limit for correct answer
                    resetTimer();
                    
                    // Correct answer animation
                    selectedButton.setBackgroundResource(R.drawable.correct_answer_background);
                    selectedButton.setTextColor(ContextCompat.getColor(this, R.color.white));
                    
                    // Celebrate with emoji animation
                    if (emojiGrid != null) {
                        for (int i = 0; i < emojiGrid.getChildCount(); i++) {
                            View emoji = emojiGrid.getChildAt(i);
                            if (emoji != null) {
                                emoji.animate()
                                    .scaleX(1.2f)
                                    .scaleY(1.2f)
                                    .setDuration(200)
                                    .withEndAction(() -> {
                                        emoji.animate()
                                            .scaleX(1f)
                                            .scaleY(1f)
                                            .setDuration(200)
                                            .start();
                                    })
                                    .setStartDelay(i * 50)
                                    .start();
                            }
                        }
                    }
                } else {
                    // Reset consecutive correct answers on wrong answer
                    consecutiveCorrectAnswers = 0;
                    
                    // Wrong answer animation
                    selectedButton.setBackgroundResource(R.drawable.wrong_answer_background);
                    selectedButton.setTextColor(ContextCompat.getColor(this, R.color.white));
                    
                    // Shake animation for wrong answer
                    android.view.animation.Animation shake = new android.view.animation.TranslateAnimation(0, 10, 0, 0);
                    shake.setDuration(50);
                    shake.setRepeatCount(3);
                    shake.setRepeatMode(android.view.animation.Animation.REVERSE);
                    selectedButton.startAnimation(shake);
                }

                // Wait briefly to show the result before moving to next question
                optionsContainer.postDelayed(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        generateQuestion();
                    }
                }, 1500);
            }
        } catch (Exception e) {
            // Recover gracefully from any errors
            if (!isFinishing() && !isDestroyed()) {
                generateQuestion();
            }
        }
    }

    private void playAnswerSound(boolean isCorrect) {
        try {
            if (isCorrect) {
                // Play correct answer sound
                if (correctSoundPlayer != null) {
                    if (correctSoundPlayer.isPlaying()) {
                        correctSoundPlayer.seekTo(0); // Reset to beginning if already playing
                    }
                    correctSoundPlayer.start();
                }
            } else {
                // Play wrong answer sound
                if (wrongSoundPlayer != null) {
                    if (wrongSoundPlayer.isPlaying()) {
                        wrongSoundPlayer.seekTo(0); // Reset to beginning if already playing
                    }
                    wrongSoundPlayer.start();
                }
            }
        } catch (Exception e) {
            android.util.Log.e("GameActivity", "Error playing sound: " + e.getMessage());
            // Continue without sound if there's an error
        }
    }

    private void resetTimer() {
        if (timer != null) {
            timer.cancel();
        }
        
        // Reset to current time limit (which may be reduced based on consecutive correct answers)
        timeRemaining = currentTimerDuration;
        startTimer(timeRemaining);
    }

    private void reduceTimerDuration() {
        // Calculate new timer duration
        int newDuration = currentTimerDuration - TIME_REDUCTION;
        
        // Ensure we don't go below minimum duration
        currentTimerDuration = Math.max(newDuration, MIN_TIMER_DURATION);
        
        // Update progress bar max
        timerProgressBar.setMax(currentTimerDuration);
        
        // Reset timer to new duration
        timeRemaining = currentTimerDuration;
        startTimer(timeRemaining);
        
        // Show speed up animation and message
        showSpeedUpAnimation();
    }

    private void showSpeedUpAnimation() {
        // Create and show a temporary message
        TextView speedUpText = new TextView(this);
        speedUpText.setText("⚡ Speed Up! ⚡");
        speedUpText.setTextSize(24);
        speedUpText.setTextColor(ContextCompat.getColor(this, R.color.primary_purple));
        speedUpText.setTypeface(null, android.graphics.Typeface.BOLD);
        speedUpText.setGravity(android.view.Gravity.CENTER);
        
        // Add to the layout
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = android.view.Gravity.CENTER;
        
        FrameLayout rootView = findViewById(android.R.id.content);
        rootView.addView(speedUpText, params);
        
        // Animate
        speedUpText.setAlpha(0f);
        speedUpText.setScaleX(0.5f);
        speedUpText.setScaleY(0.5f);
        
        speedUpText.animate()
            .alpha(1f)
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(300)
            .withEndAction(() -> 
                speedUpText.animate()
                    .alpha(0f)
                    .scaleX(0.5f)
                    .scaleY(0.5f)
                    .setDuration(300)
                    .withEndAction(() -> rootView.removeView(speedUpText))
                    .start()
            )
            .start();
    }

    private void updateScore() {
        scoreText.setText(String.format("Score: %d/%d", currentScore, totalQuestions - 1));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
        
        // Clean up MediaPlayer instances to prevent memory leaks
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
        
        // Stop any currently playing sounds when pausing
        stopAllSounds();
        
        if (!isPaused) {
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
        android.util.Log.d("GameActivity", "togglePause called, current state: " + isPaused);
        isPaused = !isPaused;
        
        if (isPaused) {
            android.util.Log.d("GameActivity", "Pausing game");
            // Pause the game
            if (timer != null) {
                timer.cancel();
            }
            pauseMenuContainer.setVisibility(View.VISIBLE);
            
            // Animate pause menu appearance
            pauseMenuView.setAlpha(0f);
            pauseMenuView.animate()
                .alpha(1f)
                .setDuration(300)
                .start();
            
            // Disable interaction with game elements
            optionsContainer.setEnabled(false);
            for (int i = 0; i < optionsContainer.getChildCount(); i++) {
                optionsContainer.getChildAt(i).setEnabled(false);
            }
            if (emojiGrid != null) {
                emojiGrid.setEnabled(false);
            }
        } else {
            android.util.Log.d("GameActivity", "Resuming game");
            // Animate pause menu disappearance
            pauseMenuView.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction(() -> {
                    pauseMenuContainer.setVisibility(View.GONE);
                    
                    // Re-enable interaction with game elements
                    optionsContainer.setEnabled(true);
                    for (int i = 0; i < optionsContainer.getChildCount(); i++) {
                        optionsContainer.getChildAt(i).setEnabled(true);
                    }
                    if (emojiGrid != null) {
                        emojiGrid.setEnabled(true);
                    }
                    
                    // Resume the timer with remaining time
                    startTimer(timeRemaining);
                })
                .start();
        }
    }
} 