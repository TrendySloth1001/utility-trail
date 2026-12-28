package com.utilitytrail.app.feature.sidebar.key;

/** Runs with ADB-level access inside Shizuku, so it can only switch one fixed list of apps off and on. */
interface IEssentialSpaceService {
    /** Shizuku calls this fixed transaction to end the process. */
    void destroy() = 16777114;

    /** The change is the position in SpaceCommand.Change. */
    void change(String packageName, int change) = 1;
}
