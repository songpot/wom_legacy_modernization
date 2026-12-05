package com.cat.wom.api.web;

import java.util.List;

/** Paged envelope shared by every UI list endpoint. */
public record PageResponse<T>(List<T> items, long total, int page, int size) {
}
