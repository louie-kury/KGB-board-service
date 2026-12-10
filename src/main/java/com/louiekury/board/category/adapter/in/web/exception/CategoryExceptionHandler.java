package com.louiekury.board.category.adapter.in.web.exception;

import com.louiekury.board.category.adapter.in.web.CategoryController;
import com.louiekury.board.category.domain.exception.CategoryNameAlreadyExistsException;
import com.louiekury.board.category.domain.exception.CategoryNotFoundException;
import com.louiekury.board.common.response.BaseResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = CategoryController.class)
public class CategoryExceptionHandler {

    @ExceptionHandler(CategoryNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public BaseResponseEntity<Void> categoryNotFound(CategoryNotFoundException categoryNotFoundException) {
        return new BaseResponseEntity<>(HttpStatus.NOT_FOUND.value(), categoryNotFoundException.getMessage(), null);
    }

    @ExceptionHandler(CategoryNameAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public BaseResponseEntity<Void> nameAlreadyExists(CategoryNameAlreadyExistsException categoryNameAlreadyExistsException) {
        return new BaseResponseEntity<>(HttpStatus.CONFLICT.value(), categoryNameAlreadyExistsException.getMessage(), null);
    }
}
