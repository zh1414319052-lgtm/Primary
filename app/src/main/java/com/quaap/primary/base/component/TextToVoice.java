package com.quaap.primary.base.component;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Locale;

/**
 * Created by tom on 12/18/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (English locale selection for spelling words & non-hanging failure handling).
 * <p>
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */
public class TextToVoice implements TextToSpeech.OnInitListener {
    private TextToSpeech mTts = null;
    private final Context mContext;
    private volatile boolean isInit = false;
    private volatile boolean initFailed = false;

    private float mPitch = 0.9f;
    private float mSpeed = 0.75f;
    private int utterid = 0;
    private volatile VoiceReadyListener mFil;
    private volatile boolean fullyInited = false;

    public TextToVoice(Context context) {
        mContext = context.getApplicationContext();
        try {
            mTts = new TextToSpeech(mContext, this);
            mTts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String s) {
                }

                @Override
                public void onDone(String s) {
                    VoiceReadyListener listener = mFil;
                    if (!fullyInited) {
                        fullyInited = true;
                        if (listener != null) listener.onVoiceReady(TextToVoice.this);
                    } else {
                        if (listener != null) listener.onSpeakComplete(TextToVoice.this);
                    }
                }

                @Override
                @Deprecated
                public void onError(String s) {
                    handleTtsError(s);
                }

                @Override
                public void onError(String utteranceId, int errorCode) {
                    handleTtsError(utteranceId + " (code=" + errorCode + ")");
                }
            });
        } catch (Exception e) {
            Log.e("TextToVoice", "Failed creating TTS engine", e);
            initFailed = true;
        }
    }

    private void handleTtsError(String detail) {
        Log.e("TextToVoice", "TTS error: " + detail);
        VoiceReadyListener listener = mFil;
        if (listener != null) {
            listener.onError(TextToVoice.this);
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && mTts != null) {
            setPitch(mPitch);
            setSpeed(mSpeed);

            int result = mTts.setLanguage(Locale.US);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                result = mTts.setLanguage(Locale.ENGLISH);
            }
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                result = mTts.setLanguage(Locale.getDefault());
            }

            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w("TextToVoice", "English TTS language data unavailable");
                initFailed = true;
                VoiceReadyListener listener = mFil;
                if (listener != null) {
                    listener.onError(this);
                }
                return;
            }

            isInit = true;
            fullyInited = true;
            initFailed = false;
            VoiceReadyListener listener = mFil;
            if (listener != null) {
                listener.onVoiceReady(this);
            }
        } else {
            Log.e("TextToVoice", "Initialization failed: " + status);
            initFailed = true;
            VoiceReadyListener listener = mFil;
            if (listener != null) {
                listener.onError(this);
            }
        }
    }

    public void shutDown() {
        isInit = false;
        fullyInited = false;
        mFil = null;
        if (mTts != null) {
            try {
                mTts.shutdown();
            } catch (Exception ignored) {
            }
            mTts = null;
        }
    }

    public void speak(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (isInit && mTts != null) {
            mTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "utt" + (utterid++));
        } else {
            Log.w("TextToVoice", "TTS not initialized when speaking: " + text);
            VoiceReadyListener listener = mFil;
            if (listener != null) {
                listener.onError(this);
            }
        }
    }

    public void stop() {
        if (mTts != null && isInit) {
            try {
                mTts.stop();
            } catch (Exception ignored) {
            }
        }
    }

    public float getPitch() {
        return mPitch;
    }

    private void setPitch(float pitch) {
        mPitch = pitch;
        if (mTts != null) {
            mTts.setPitch(pitch);
        }
    }

    public float getSpeed() {
        return mSpeed;
    }

    private void setSpeed(float speed) {
        mSpeed = speed;
        if (mTts != null) {
            mTts.setSpeechRate(speed);
        }
    }

    public boolean isReady() {
        return fullyInited;
    }

    public boolean isFailed() {
        return initFailed;
    }

    public void setVoiceReadyListener(VoiceReadyListener fil) {
        mFil = fil;
    }

    public interface VoiceReadyListener {
        void onVoiceReady(TextToVoice ttv);

        void onSpeakComplete(TextToVoice ttv);

        void onError(TextToVoice ttv);
    }
}
