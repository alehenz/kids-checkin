package kidscheckin.model;

public class Room {
    private int roomId;
    private String name;
    private int capacity;
    private int minAge;
    private int maxAge;

    public Room(int roomId, String name, int capacity, int minAge, int maxAge) {
        this.roomId = roomId;
        this.name = name;
        this.capacity = capacity;
        this.minAge = minAge;
        this.maxAge = maxAge;
    }

    public boolean accepts(int age) {
        return age >= minAge && age <= maxAge;
    }

    public int getRoomId() { return roomId; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public int getMinAge() { return minAge; }
    public int getMaxAge() { return maxAge; }

    @Override
    public String toString() {
        return name;
    }
}
