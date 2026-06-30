package com.caremate.global.response;

import lombok.Getter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Collections;
import java.util.List;

@Getter
public class PageResponse<T> {
    private final List<T> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final boolean first;
    private final boolean last;

    private PageResponse(Page<T> page){
        this.content = page.getContent();
        this.page = page.getNumber();
        this.size = page.getSize();
        this.totalElements = page.getTotalElements();
        this.totalPages = page.getTotalPages();
        this.first = page.isFirst();
        this.last = page.isLast();
    }

    public static <T> PageResponse<T> of(Page<T> pageResponse){
        return new PageResponse<>(pageResponse);
    }

    public static <T> PageResponse<T> ofSingle(T item) {
        Page<T> page = new PageImpl<>(List.of(item), PageRequest.of(0, 1), 1);
        return new PageResponse<>(page);
    }

    public static <T> PageResponse<T> empty() {
        Page<T> page = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 1), 0);
        return new PageResponse<>(page);
    }

}