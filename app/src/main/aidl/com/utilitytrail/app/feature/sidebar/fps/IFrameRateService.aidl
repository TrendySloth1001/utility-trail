package com.utilitytrail.app.feature.sidebar.fps;

/** Runs with ADB-level access inside Shizuku, so it offers one fixed reading and accepts no input. */
interface IFrameRateService {
    /** Shizuku calls this fixed transaction to end the process. */
    void destroy() = 16777114;

    /** Frames per second of the app on the main screen, or a negative number if there is none. */
    float readFrameRate() = 1;
}
