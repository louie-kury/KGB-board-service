package com.louiekury.board.category.adapter.in.web;

import com.louiekury.board.category.adapter.in.web.mapper.CategoryVoMapper;
import com.louiekury.board.category.adapter.in.web.vo.CategoryPageResponseVo;
import com.louiekury.board.category.adapter.in.web.vo.CreateCategoryRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.CreateCategoryResponseVo;
import com.louiekury.board.category.adapter.in.web.vo.GetCategoriesRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.UpdateCategoryRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.UpdateCategoryResponseVo;
import com.louiekury.board.category.application.port.in.command.CreateCategoryUseCase;
import com.louiekury.board.category.application.port.in.command.DeleteCategoryUseCase;
import com.louiekury.board.category.application.port.in.command.UpdateCategoryUseCase;
import com.louiekury.board.category.application.port.in.query.GetCategoriesUseCase;
import com.louiekury.board.common.UuidFormat;
import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.common.web.GatewayAccountHeader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@Tag(name = "카테고리")
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CreateCategoryUseCase createCategoryUseCase;
    private final DeleteCategoryUseCase deleteCategoryUseCase;
    private final UpdateCategoryUseCase updateCategoryUseCase;
    private final GetCategoriesUseCase getCategoriesUseCase;
    private final CategoryVoMapper categoryVoMapper;

    public CategoryController(CreateCategoryUseCase createCategoryUseCase, DeleteCategoryUseCase deleteCategoryUseCase,
                              UpdateCategoryUseCase updateCategoryUseCase, GetCategoriesUseCase getCategoriesUseCase,
                              CategoryVoMapper categoryVoMapper) {
        this.createCategoryUseCase = createCategoryUseCase;
        this.deleteCategoryUseCase = deleteCategoryUseCase;
        this.updateCategoryUseCase = updateCategoryUseCase;
        this.getCategoriesUseCase = getCategoriesUseCase;
        this.categoryVoMapper = categoryVoMapper;
    }

    @Operation(summary = "카테고리 목록 조회", description = "로그인한 회원이 이름 오름차순으로 20개씩 조회합니다. q를 입력하면 이름에 검색어가 포함된 카테고리를 반환합니다.")
    @GetMapping
    public BaseResponseEntity<CategoryPageResponseVo> getCategories(
            WebRequest webRequest, @Valid @ParameterObject @ModelAttribute GetCategoriesRequestVo getCategoriesRequestVo) {
        GatewayAccountHeader.require(webRequest);
        return BaseResponseEntity.ok(categoryVoMapper.toCategoryPageResponseVo(
                getCategoriesUseCase.getCategories(categoryVoMapper.toGetCategoriesRequestDto(getCategoriesRequestVo))));
    }

    @Operation(summary = "카테고리 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseEntity<CreateCategoryResponseVo> createCategory(
            @Valid @RequestBody CreateCategoryRequestVo createCategoryRequestVo) {
        return BaseResponseEntity.created(
                categoryVoMapper.toCreateResponseVo(
                        createCategoryUseCase.createCategory(categoryVoMapper.toCreateRequestDto(createCategoryRequestVo))),
                "카테고리를 생성했습니다.");
    }

    @Operation(summary = "카테고리 이름 수정")
    @PatchMapping("/{categoryUuid}")
    public BaseResponseEntity<UpdateCategoryResponseVo> updateCategory(
            @PathVariable @Pattern(regexp = UuidFormat.REGEX) String categoryUuid,
            @Valid @RequestBody UpdateCategoryRequestVo updateCategoryRequestVo) {
        return BaseResponseEntity.ok(categoryVoMapper.toUpdateResponseVo(
                updateCategoryUseCase.updateCategory(categoryUuid, categoryVoMapper.toUpdateRequestDto(updateCategoryRequestVo))),
                "카테고리 이름을 수정했습니다.");
    }

    @Operation(summary = "카테고리 삭제", description = "해당 카테고리를 사용하던 게시글은 카테고리 미지정 상태로 유지됩니다. \n" +
            "현재 구조상 카테고리가 특정 게시판에 종속이 되지 않아서 모든 카테고리의 목록을 조회하고 있습니다.")
    @DeleteMapping("/{categoryUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable @Pattern(regexp = UuidFormat.REGEX) String categoryUuid) {
        deleteCategoryUseCase.deleteCategory(categoryUuid);
    }

}
