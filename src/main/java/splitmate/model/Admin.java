package splitmate.model;

/** The house admin, e.g. the main tenant. Has full permissions. */
public class Admin extends User {

    public Admin(int userId, int houseId, String fullName, String username, boolean deleted) {
        super(userId, houseId, fullName, username, deleted);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public boolean canManageHousemates() {
        return true;
    }

    @Override
    public boolean canManageHouseSettings() {
        return true;
    }
}
