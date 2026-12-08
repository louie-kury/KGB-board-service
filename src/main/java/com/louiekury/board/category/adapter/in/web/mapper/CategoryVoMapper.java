package com.louiekury.board.category.adapter.in.web.mapper;

import com.louiekury.board.category.adapter.in.web.vo.CategoryPageResponseVo;
import com.louiekury.board.category.adapter.in.web.vo.CreateCategoryRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.CreateCategoryResponseVo;
import com.louiekury.board.category.adapter.in.web.vo.GetCategoriesRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.GetCategoryResponseVo;
import com.louiekury.board.category.adapter.in.web.vo.UpdateCategoryRequestVo;
import com.louiekury.board.category.adapter.in.web.vo.UpdateCategoryResponseVo;
import com.louiekury.board.category.application.port.in.dto.CreateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.CreateCategoryResponseDto;
import com.louiekury.board.category.application.port.in.dto.GetCategoriesRequestDto;
import com.louiekury.board.category.application.port.in.dto.GetCategoryResponseDto;
import com.louiekury.board.category.application.port.in.dto.UpdateCategoryRequestDto;
import com.louiekury.board.category.application.port.in.dto.UpdateCategoryResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class CategoryVoMapper {

    public GetCategoriesRequestDto toGetCategoriesRequestDto(GetCategoriesRequestVo getCategoriesRequestVo) {
        return new GetCategoriesRequestDto(getCategoriesRequestVo.getPage(), getCategoriesRequestVo.getQ());
    }

    public CategoryPageResponseVo toCategoryPageResponseVo(Page<GetCategoryResponseDto> getCategoryResponseDtoPage) {
        return new CategoryPageResponseVo(getCategoryResponseDtoPage.map(this::toGetCategoryResponseVo).getContent(),
                getCategoryResponseDtoPage.getNumber(), getCategoryResponseDtoPage.getSize(),
                getCategoryResponseDtoPage.getTotalElements(), getCategoryResponseDtoPage.getTotalPages(),
                getCategoryResponseDtoPage.getNumber() < getCategoryResponseDtoPage.getTotalPages() - 1);
    }

    private GetCategoryResponseVo toGetCategoryResponseVo(GetCategoryResponseDto getCategoryResponseDto) {
        return new GetCategoryResponseVo(getCategoryResponseDto.getCategoryUuid(), getCategoryResponseDto.getName());
    }

    public CreateCategoryRequestDto toCreateRequestDto(CreateCategoryRequestVo createCategoryRequestVo) {
        return CreateCategoryRequestDto.builder().name(createCategoryRequestVo.getName()).build();
    }

    public CreateCategoryResponseVo toCreateResponseVo(CreateCategoryResponseDto createCategoryResponseDto) {
        return new CreateCategoryResponseVo(createCategoryResponseDto.getCategoryUuid(), createCategoryResponseDto.getName());
    }

    public UpdateCategoryRequestDto toUpdateRequestDto(UpdateCategoryRequestVo updateCategoryRequestVo) {
        return new UpdateCategoryRequestDto(updateCategoryRequestVo.getName());
    }

    public UpdateCategoryResponseVo toUpdateResponseVo(UpdateCategoryResponseDto updateCategoryResponseDto) {
        return new UpdateCategoryResponseVo(updateCategoryResponseDto.getCategoryUuid(), updateCategoryResponseDto.getName());
    }
}
