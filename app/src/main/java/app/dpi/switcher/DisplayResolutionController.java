package app.dpi.switcher;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.graphics.Point;
import android.os.Build;
import android.provider.Settings;
import android.view.Display;
import java.lang.reflect.Method;

/**
 * Minimal adaptation of Scalara's hidden IWindowManager controller.
 * Changes: package and application integration adapted for DPI.
 * Original approach: https://github.com/OhMyDitzzy/Scalara
 */
@SuppressLint("PrivateApi")
public final class DisplayResolutionController {
    private static final int USER_ID = -3;
    private static final String[] BLACKLIST_KEYS = {
        "hidden_api_policy", "hidden_api_policy_pre_p_apps", "hidden_api_policy_p_apps"
    };
    private final Object windowManager;

    public DisplayResolutionController(ContentResolver resolver) throws ReflectiveOperationException {
        for (String key : BLACKLIST_KEYS) Settings.Global.putInt(resolver, key, 1);
        Class<?> global = Class.forName(WindowManagerConstants.WindowManagerGlobal.CLASS_NAME);
        Method getter = global.getMethod(WindowManagerConstants.WindowManagerGlobal.GET_WINDOW_MANAGER_SERVICE);
        windowManager = getter.invoke(null);
    }

    private Class<?> api() throws ClassNotFoundException {
        return Class.forName(WindowManagerConstants.IWindowManager.CLASS_NAME);
    }

    public Point getRealResolution() throws ReflectiveOperationException {
        Method method = api().getMethod(WindowManagerConstants.IWindowManager.GET_INITIAL_DISPLAY_SIZE, int.class, Point.class);
        Point point = new Point();
        method.invoke(windowManager, Display.DEFAULT_DISPLAY, point);
        return point;
    }

    public int getRealDensity() throws ReflectiveOperationException {
        Method method = api().getMethod(WindowManagerConstants.IWindowManager.GET_INITIAL_DISPLAY_DENSITY, int.class);
        return (int) method.invoke(windowManager, Display.DEFAULT_DISPLAY);
    }

    public void setResolution(int width, int height) throws ReflectiveOperationException {
        api().getMethod(WindowManagerConstants.IWindowManager.SET_FORCED_DISPLAY_SIZE, int.class, int.class, int.class)
            .invoke(windowManager, Display.DEFAULT_DISPLAY, width, height);
    }

    public void clearResolution() throws ReflectiveOperationException {
        api().getMethod(WindowManagerConstants.IWindowManager.CLEAR_FORCED_DISPLAY_SIZE, int.class)
            .invoke(windowManager, Display.DEFAULT_DISPLAY);
    }

    public void setDensity(int dpi) throws ReflectiveOperationException {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.N_MR1) {
            api().getMethod(WindowManagerConstants.IWindowManager.SET_FORCED_DISPLAY_DENSITY, int.class, int.class)
                .invoke(windowManager, Display.DEFAULT_DISPLAY, dpi);
        } else {
            api().getMethod(WindowManagerConstants.IWindowManager.SET_FORCED_DISPLAY_DENSITY_FOR_USER, int.class, int.class, int.class)
                .invoke(windowManager, Display.DEFAULT_DISPLAY, dpi, USER_ID);
        }
    }

    public void clearDensity() throws ReflectiveOperationException {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.N_MR1) {
            api().getMethod(WindowManagerConstants.IWindowManager.CLEAR_FORCED_DISPLAY_DENSITY, int.class)
                .invoke(windowManager, Display.DEFAULT_DISPLAY);
        } else {
            api().getMethod(WindowManagerConstants.IWindowManager.CLEAR_FORCED_DISPLAY_DENSITY_FOR_USER, int.class, int.class)
                .invoke(windowManager, Display.DEFAULT_DISPLAY, USER_ID);
        }
    }
}
