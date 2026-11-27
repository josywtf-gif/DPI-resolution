package app.dpi.switcher;

final class WindowManagerConstants {
    private WindowManagerConstants() {}
    static final class WindowManagerGlobal {
        static final String CLASS_NAME = "android.view.WindowManagerGlobal";
        static final String GET_WINDOW_MANAGER_SERVICE = "getWindowManagerService";
    }
    static final class IWindowManager {
        static final String CLASS_NAME = "android.view.IWindowManager";
        static final String SET_FORCED_DISPLAY_SIZE = "setForcedDisplaySize";
        static final String CLEAR_FORCED_DISPLAY_SIZE = "clearForcedDisplaySize";
        static final String SET_FORCED_DISPLAY_DENSITY = "setForcedDisplayDensity";
        static final String SET_FORCED_DISPLAY_DENSITY_FOR_USER = "setForcedDisplayDensityForUser";
        static final String CLEAR_FORCED_DISPLAY_DENSITY = "clearForcedDisplayDensity";
        static final String CLEAR_FORCED_DISPLAY_DENSITY_FOR_USER = "clearForcedDisplayDensityForUser";
        static final String GET_INITIAL_DISPLAY_SIZE = "getInitialDisplaySize";
        static final String GET_INITIAL_DISPLAY_DENSITY = "getInitialDisplayDensity";
    }
}
