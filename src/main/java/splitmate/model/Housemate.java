package splitmate.model;

/** A normal housemate (student or working adult). */
public class Housemate extends User {

    public Housemate(int userId, int houseId, String fullName, String username, boolean deleted) {
        super(userId, houseId, fullName, username, deleted);
    }

    @Override
    public Role getRole() {
        return Role.HOUSEMATE;
    }

    @Override
    public boolean canManageHousemates() {
        return false;
    }

    @Override
    public boolean canManageHouseSettings() {
        return false;
    }
}
