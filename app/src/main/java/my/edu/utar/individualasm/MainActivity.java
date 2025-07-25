package my.edu.utar.individualasm;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioGroup;
import androidx.cardview.widget.CardView;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.view.WindowManager;

public class MainActivity extends AppCompatActivity {
    private boolean isHardMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Hide status bar and make app fullscreen
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        
        // Hide navigation bar and make the app truly immersive
        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                     | View.SYSTEM_UI_FLAG_FULLSCREEN
                     | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                     | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                     | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                     | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        decorView.setSystemUiVisibility(uiOptions);
        
        setContentView(R.layout.activity_main);

        // Initialize UI components
        CardView countingCard = findViewById(R.id.countingCard);
        CardView numberRecognitionCard = findViewById(R.id.numberRecognitionCard);
        CardView missingNumberCard = findViewById(R.id.missingNumberCard);
        RadioGroup difficultyGroup = findViewById(R.id.difficultyGroup);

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
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("GAME_MODE", gameMode);
        intent.putExtra("IS_HARD_MODE", isHardMode);
        startActivity(intent);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            View decorView = getWindow().getDecorView();
            int uiOptions = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                         | View.SYSTEM_UI_FLAG_FULLSCREEN
                         | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                         | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                         | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                         | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            decorView.setSystemUiVisibility(uiOptions);
        }
    }
}