package e9.c3.dto;

public record ReturnSummaryDTO(String id, String resource, double value, long daysLate,
                               boolean damaged, boolean validated) {
    @Override
    public String toString() {
        return resource + " | " + daysLate + " days late | " + id.substring(0, 8);
    }
}
