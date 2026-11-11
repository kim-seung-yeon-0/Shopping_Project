
package com.example.shopping_project.service.productservice;

import com.example.shopping_project.dto.productdto.ProductDto;
import com.example.shopping_project.entity.productentity.CategoryEntity;
import com.example.shopping_project.entity.productentity.PetType;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.entity.productentity.ProductSort;
import com.example.shopping_project.repository.productrepository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    public static final int PAGE_SIZE = 12;

    // 기본 상품 이미지 경로
    private static final String DEFAULT_PRODUCT_IMAGE = "/images/sample.jpg";

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepository,
                          CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
    }

    private static final BigDecimal PRICE_FLOOR = BigDecimal.ZERO;
    private static final BigDecimal PRICE_CEILING =
            new BigDecimal("999999999");

    @Transactional(readOnly = true)
    public Page<ProductEntity> searchActive(
            String keyword,
            Long categoryId,
            PetType petType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int page) {

        return searchActive(
                keyword,
                categoryId,
                petType,
                minPrice,
                maxPrice,
                null,
                false,
                page
        );
    }

    @Transactional(readOnly = true)
    public Page<ProductEntity> searchActive(
            String keyword,
            Long categoryId,
            PetType petType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            ProductSort sort,
            boolean inStockOnly,
            int page) {

        BigDecimal effectiveMin =
                minPrice == null ? PRICE_FLOOR : minPrice;

        BigDecimal effectiveMax =
                maxPrice == null ? PRICE_CEILING : maxPrice;

        ProductSort effectiveSort =
                sort == null ? ProductSort.POPULAR : sort;

        int minStock = inStockOnly ? 1 : 0;

        return productRepository.search(
                blankToNull(keyword),
                categoryId,
                petType,
                effectiveMin,
                effectiveMax,
                minStock,
                false,
                PageRequest.of(
                        Math.max(page, 0),
                        PAGE_SIZE,
                        effectiveSort.getSort()
                )
        );
    }

    @Transactional(readOnly = true)
    public List<ProductEntity> findBestsellers(int limit) {

        int size = Math.max(limit, 1);

        return productRepository
                .findByIsActiveTrueOrderBySalesCountDescProductIdDesc(
                        PageRequest.of(0, size)
                )
                .getContent();
    }

    @Transactional(readOnly = true)
    public Page<ProductEntity> searchAdmin(
            String keyword,
            Long categoryId,
            PetType petType,
            int page) {

        return productRepository.search(
                blankToNull(keyword),
                categoryId,
                petType,
                PRICE_FLOOR,
                PRICE_CEILING,
                0,
                true,
                PageRequest.of(
                        Math.max(page, 0),
                        PAGE_SIZE,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC,
                                "updatedAt",
                                "productId"
                        )
                )
        );
    }

    @Transactional(readOnly = true)
    public ProductEntity getActiveProduct(Long productId) {

        ProductEntity product =
                productRepository.findWithCategoryByProductId(productId)
                        .orElseThrow(() ->
                                new NotFoundException("상품을 찾을 수 없습니다.")
                        );

        if (!Boolean.TRUE.equals(product.getIsActive())
                || !Boolean.TRUE.equals(product.getCategory().getIsActive())) {

            throw new NotFoundException("상품을 찾을 수 없습니다.");
        }

        return product;
    }

    @Transactional(readOnly = true)
    public ProductEntity getProduct(Long productId) {

        return productRepository.findWithCategoryByProductId(productId)
                .orElseThrow(() ->
                        new NotFoundException("상품을 찾을 수 없습니다.")
                );
    }

    // ==========================================
    // 상품 등록
    // ==========================================

    public ProductEntity create(ProductDto form) {

        CategoryEntity category =
                categoryService.getCategory(form.getCategoryId());

        ProductEntity product = new ProductEntity(
                category,
                form.getProductName().trim(),
                blankToNull(form.getDescription()),
                form.getPrice(),
                form.getStock(),
                form.getSalesCount() == null ? 0 : form.getSalesCount(),
                form.getPetType(),

                // 이미지 URL이 비어 있으면 기본 이미지 저장
                getImageUrlOrDefault(form.getImageUrl())
        );

        product.setImageUrl2(blankToNull(form.getImageUrl2()));
        product.setImageUrl3(blankToNull(form.getImageUrl3()));

        product.setAllergyInfo(
                convertAllergies(form.getAllergies())
        );

        product.setIsActive(
                form.getIsActive() == null || form.getIsActive()
        );

        return productRepository.save(product);
    }

    // ==========================================
    // 상품 수정
    // ==========================================

    public ProductEntity update(Long productId, ProductDto form) {

        ProductEntity product = getProduct(productId);

        CategoryEntity category =
                categoryService.getCategory(form.getCategoryId());

        product.setCategory(category);
        product.setProductName(form.getProductName().trim());
        product.setDescription(blankToNull(form.getDescription()));
        product.setPrice(form.getPrice());
        product.setStock(form.getStock());

        product.setSalesCount(
                form.getSalesCount() == null ? 0 : form.getSalesCount()
        );

        product.setPetType(form.getPetType());

        // 이미지 URL이 비어 있으면 기본 이미지 저장
        product.setImageUrl(
                getImageUrlOrDefault(form.getImageUrl())
        );

        product.setImageUrl2(blankToNull(form.getImageUrl2()));
        product.setImageUrl3(blankToNull(form.getImageUrl3()));

        product.setAllergyInfo(
                convertAllergies(form.getAllergies())
        );

        product.setIsActive(
                form.getIsActive() == null || form.getIsActive()
        );

        return product;
    }

    // ==========================================
    // 상품 판매 비활성화
    // ==========================================

    public void deactivate(Long productId) {
        getProduct(productId).deactivate();
    }

    // ==========================================
    // 상품 삭제
    // ==========================================

    public void delete(Long productId) {
        productRepository.delete(getProduct(productId));
    }

    // ==========================================
    // 기본 이미지 처리
    // ==========================================

    private String getImageUrlOrDefault(String imageUrl) {

        if (imageUrl == null || imageUrl.isBlank()) {
            return DEFAULT_PRODUCT_IMAGE;
        }

        return imageUrl.trim();
    }

    // ==========================================
    // 빈 문자열 처리
    // ==========================================

    private String blankToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // ==========================================
    // 알레르기 정보 변환
    // ==========================================

    private String convertAllergies(List<String> allergies) {

        if (allergies == null || allergies.isEmpty()) {
            return null;
        }

        return allergies.stream()
                .filter(allergy ->
                        allergy != null && !allergy.isBlank()
                )
                .map(String::trim)
                .distinct()
                .collect(java.util.stream.Collectors.joining(","));
    }
}
