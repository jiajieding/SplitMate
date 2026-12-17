package splitmate.model;

/** A shared rented house. Every user belongs to one house. */
public class House {

    private final int houseId;
    private final String houseName;
    private final String address;

    public House(int houseId, String houseName, String address) {
        this.houseId = houseId;
        this.houseName = houseName;
        this.address = address;
    }

    public int getHouseId() {
        return houseId;
    }

    public String getHouseName() {
        return houseName;
    }

    public String getAddress() {
        return address;
    }
}
