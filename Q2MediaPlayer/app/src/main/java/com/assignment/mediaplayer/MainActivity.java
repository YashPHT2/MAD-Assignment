package com.assignment.mediaplayer;

import android.content.Intent;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.assignment.mediaplayer.databinding.ActivityMainBinding;

import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private enum MediaMode {
        NONE,
        AUDIO,
        VIDEO
    }

    private ActivityMainBinding binding;
    private MediaPlayer audioPlayer;
    private ExoPlayer videoPlayer;
    private Uri currentAudioUri;
    private Uri currentVideoUri;
    private MediaMode activeMode = MediaMode.NONE;
    private boolean isVideoPrepared = false;

    private final ActivityResultLauncher<Intent> audioPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }

                Uri selectedUri = result.getData().getData();
                if (selectedUri == null) {
                    return;
                }

                int persistableFlags = result.getData().getFlags()
                        & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

                if (persistableFlags != 0) {
                    try {
                        getContentResolver().takePersistableUriPermission(selectedUri, persistableFlags);
                    } catch (SecurityException | IllegalArgumentException ignored) {
                        // Some providers do not support persistable permissions. The current read grant is enough.
                    }
                }

                prepareAudio(selectedUri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupVideoPlayer();

        binding.openFileButton.setOnClickListener(view -> openAudioFilePicker());
        binding.openUrlButton.setOnClickListener(view -> openVideoFromText());
        binding.playButton.setOnClickListener(view -> playActiveMedia());
        binding.pauseButton.setOnClickListener(view -> pauseActiveMedia());
        binding.stopButton.setOnClickListener(view -> stopActiveMedia());
        binding.restartButton.setOnClickListener(view -> restartActiveMedia());

        updateStatus(getString(R.string.status_idle));
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (audioPlayer != null && audioPlayer.isPlaying()) {
            audioPlayer.pause();
        }
        if (videoPlayer != null) {
            videoPlayer.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releaseAudioPlayer();
        releaseVideoPlayer();
    }

    private void setupVideoPlayer() {
        videoPlayer = new ExoPlayer.Builder(this).build();
        binding.videoPlayerView.setPlayer(videoPlayer);
        videoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (activeMode != MediaMode.VIDEO) {
                    return;
                }

                if (playbackState == Player.STATE_BUFFERING) {
                    updateStatus(getString(R.string.status_video_loading));
                } else if (playbackState == Player.STATE_READY) {
                    isVideoPrepared = true;
                    updateStatus(videoPlayer.isPlaying()
                            ? getString(R.string.status_video_playing)
                            : getString(R.string.status_video_ready));
                } else if (playbackState == Player.STATE_ENDED) {
                    updateStatus(getString(R.string.status_video_completed));
                }
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                isVideoPrepared = false;
                updateStatus(getString(R.string.error_video_playback));
                Toast.makeText(
                        MainActivity.this,
                        getString(R.string.error_video_url_hint),
                        Toast.LENGTH_LONG
                ).show();
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (activeMode == MediaMode.VIDEO && isVideoPrepared && isPlaying) {
                    updateStatus(getString(R.string.status_video_playing));
                }
            }
        });
    }

    private void openAudioFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        audioPickerLauncher.launch(intent);
    }

    private void openVideoFromText() {
        String input = binding.videoUrlInput.getText() == null
                ? ""
                : binding.videoUrlInput.getText().toString().trim();

        if (TextUtils.isEmpty(input)) {
            binding.videoUrlLayout.setError(getString(R.string.error_enter_video_url));
            return;
        }

        binding.videoUrlLayout.setError(null);
        if (!input.startsWith("http://") && !input.startsWith("https://")) {
            input = "https://" + input;
        }

        loadVideo(Uri.parse(input));
    }

    private void prepareAudio(Uri audioUri) {
        releaseAudioPlayer();
        stopVideoPlayback();

        try {
            MediaPlayer player = new MediaPlayer();
            player.setDataSource(this, audioUri);
            player.setOnPreparedListener(mediaPlayer -> updateStatus(
                    getString(R.string.status_audio_ready, queryDisplayName(audioUri))
            ));
            player.setOnCompletionListener(mediaPlayer ->
                    updateStatus(getString(R.string.status_audio_completed)));
            player.setOnErrorListener((mediaPlayer, what, extra) -> {
                updateStatus(getString(R.string.error_audio_playback));
                return true;
            });
            player.prepare();

            audioPlayer = player;
            currentAudioUri = audioUri;
            activeMode = MediaMode.AUDIO;
            isVideoPrepared = false;
        } catch (IOException exception) {
            Toast.makeText(this, R.string.error_opening_audio, Toast.LENGTH_SHORT).show();
            updateStatus(getString(R.string.error_opening_audio));
        }
    }

    private void loadVideo(Uri videoUri) {
        releaseAudioPlayer();

        currentVideoUri = videoUri;
        activeMode = MediaMode.VIDEO;
        isVideoPrepared = false;

        videoPlayer.stop();
        videoPlayer.clearMediaItems();
        videoPlayer.setMediaItem(MediaItem.fromUri(videoUri));
        videoPlayer.prepare();
        videoPlayer.pause();

        updateStatus(getString(R.string.status_video_loading));
    }

    private void playActiveMedia() {
        if (activeMode == MediaMode.AUDIO && audioPlayer != null) {
            audioPlayer.start();
            updateStatus(getString(R.string.status_audio_playing));
            return;
        }

        if (activeMode == MediaMode.VIDEO && currentVideoUri != null) {
            if (!isVideoPrepared) {
                videoPlayer.prepare();
            }
            videoPlayer.play();
            updateStatus(getString(R.string.status_video_playing));
            return;
        }

        updateStatus(getString(R.string.error_nothing_selected));
    }

    private void pauseActiveMedia() {
        if (activeMode == MediaMode.AUDIO && audioPlayer != null && audioPlayer.isPlaying()) {
            audioPlayer.pause();
            updateStatus(getString(R.string.status_audio_paused));
            return;
        }

        if (activeMode == MediaMode.VIDEO && currentVideoUri != null && videoPlayer.isPlaying()) {
            videoPlayer.pause();
            updateStatus(getString(R.string.status_video_paused));
            return;
        }

        updateStatus(getString(R.string.status_nothing_to_pause));
    }

    private void stopActiveMedia() {
        if (activeMode == MediaMode.AUDIO && currentAudioUri != null) {
            prepareAudio(currentAudioUri);
            updateStatus(getString(R.string.status_audio_stopped));
            return;
        }

        if (activeMode == MediaMode.VIDEO && currentVideoUri != null) {
            videoPlayer.pause();
            videoPlayer.seekTo(0);
            updateStatus(getString(R.string.status_video_stopped));
            return;
        }

        updateStatus(getString(R.string.status_nothing_to_stop));
    }

    private void restartActiveMedia() {
        if (activeMode == MediaMode.AUDIO && audioPlayer != null) {
            audioPlayer.seekTo(0);
            audioPlayer.start();
            updateStatus(getString(R.string.status_audio_restarted));
            return;
        }

        if (activeMode == MediaMode.VIDEO && currentVideoUri != null) {
            videoPlayer.seekTo(0);
            videoPlayer.play();
            updateStatus(getString(R.string.status_video_restarted));
            return;
        }

        updateStatus(getString(R.string.status_nothing_to_restart));
    }

    private void releaseAudioPlayer() {
        if (audioPlayer != null) {
            if (audioPlayer.isPlaying()) {
                audioPlayer.stop();
            }
            audioPlayer.release();
            audioPlayer = null;
        }
    }

    private void stopVideoPlayback() {
        if (videoPlayer != null) {
            videoPlayer.pause();
            videoPlayer.seekTo(0);
        }
    }

    private void releaseVideoPlayer() {
        if (videoPlayer != null) {
            videoPlayer.release();
            videoPlayer = null;
        }
    }

    private void updateStatus(String status) {
        binding.statusText.setText(status);
    }

    private String queryDisplayName(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor == null) {
            return getString(R.string.label_selected_audio);
        }

        try (cursor) {
            int columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (columnIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(columnIndex);
            }
        }

        return getString(R.string.label_selected_audio);
    }
}
