package splitmate.util;

import splitmate.model.User;

/**
 * Remembers who is logged in. Every screen can call Session.getCurrentUser()
 * to know the user's id, house and role.
 */
public final class Session {

    private static User currentUser;

    private Session() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void clear() {
        currentUser = null;
    }
}
