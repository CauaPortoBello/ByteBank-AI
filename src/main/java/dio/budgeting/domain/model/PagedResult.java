package dio.budgeting.domain.model;

import java.util.List;

public record PagedResult<T>(List<T> items, long totalElements, int page, int size) {

    public PagedResult {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }
}
