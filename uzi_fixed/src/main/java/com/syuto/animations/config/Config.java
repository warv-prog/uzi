package com.syuto.animations.config;

import com.snipinko.SnipinkoConfig;
import com.syuto.animations.config.api.AnimationMode;

/**
 * Thin wrapper that reads animation settings from SnipinkoConfig
 * so everything persists through Uzi's config system.
 */
public class Config {
    public static AnimationMode mode      = AnimationMode.VANILLA;
    public static int           scale     = 100;
    public static int           swingSpeed = 6;

    public static void sync() {
        mode       = AnimationMode.fromJsonValue(SnipinkoConfig.animationMode);
        scale      = SnipinkoConfig.animationScale;
        swingSpeed = SnipinkoConfig.animationSwingSpeed;
    }
}
