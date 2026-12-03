package com.ua.gadgetshop.web.dto;

import java.util.List;

/** Вузький контракт сторінки замість Spring-типу Page (у ньому багато службових полів). */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
