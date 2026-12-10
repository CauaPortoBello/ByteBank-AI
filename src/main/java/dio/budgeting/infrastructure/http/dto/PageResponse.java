package dio.budgeting.infrastructure.http.dto;

import dio.budgeting.domain.model.PagedResult;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, long totalElements, int page, int size, int totalPages) {

    public static <S, T> PageResponse<T> from(PagedResult<S> result, Function<S, T> mapper) {
        return new PageResponse<>(result.items().stream().map(mapper).toList(), result.totalElements(),
                result.page(), result.size(), result.totalPages());
    }
}
