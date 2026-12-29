package my.edu.utar.individualasm;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioGroup;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {
    private boolean isHardMode = false;
    private RadioGroup difficultyGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Hide navigation and status bars cleanly with WindowInsetsControllerCompat
        hideSystemUI();

        setContentView(R.layout.activity_main);

        // Initialize UI components
        CardView countingCard = findViewById(R.id.countingCard);
        CardView numberRecognitionCard = findViewById(R.id.numberRecognitionCard);
        CardView missingNumberCard = findViewById(R.id.missingNumberCard);
        difficultyGroup = findViewById(R.id.difficultyGroup);

        // Sync initial difficulty selection
        isHardMode = difficultyGroup.getCheckedRadioButtonId() == R.id.hardLevel;

        // Handle difficulty selection
        difficultyGroup.setOnCheckedChangeListener((group, checkedId) -> {
            isHardMode = checkedId == R.id.hardLevel;
        });

        // Set up click listeners for each game mode
        countingCard.setOnClickListener(v -> startGame("COUNTING"));
        numberRecognitionCard.setOnClickListener(v -> startGame("RECOGNITION"));
        missingNumberCard.setOnClickListener(v -> startGame("MISSING"));
    }

    private void startGame(String gameMode) {
        if (difficultyGroup != null) {
            isHardMode = difficultyGroup.getCheckedRadioButtonId() == R.id.hardLevel;
        }
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("GAME_MODE", gameMode);
        intent.putExtra("IS_HARD_MODE", isHardMode);
        startActivity(intent);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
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
}
