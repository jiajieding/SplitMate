package splitmate.model;

/**
 * Parent class for everyone who logs in to SplitMate.
 * Admin and Housemate extend it (inheritance) and answer the
 * permission methods differently (polymorphism).
 */
public abstract class User {

    private int userId;
    private int houseId;
    private String fullName;
    private String username;
    private boolean deleted;

    protected User(int userId, int houseId, String fullName, String username, boolean deleted) {
        this.userId = userId;
        this.houseId = houseId;
        this.fullName = fullName;
        this.username = username;
        this.deleted = deleted;
    }

    /** Creates the right subclass for a role read from the database. */
    public static User create(Role role, int userId, int houseId, String fullName,
                              String username, boolean deleted) {
        if (role == Role.ADMIN) {
            return new Admin(userId, houseId, fullName, username, deleted);
        }
        return new Housemate(userId, houseId, fullName, username, deleted);
    }

    public abstract Role getRole();

    /** Only the house admin can add, edit or remove housemates. */
    public abstract boolean canManageHousemates();

    /** Only the house admin can set up recurring bills and categories. */
    public abstract boolean canManageHouseSettings();

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getHouseId() {
        return houseId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        return fullName;
    }
}
