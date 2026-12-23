package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(
        ProductRepository productRepository,
        SellerProfileRepository sellerProfileRepository
    ) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        Product product = new Product(
            requireNonBlank(request.name(), "Product name", 150),
            requireNonBlank(request.description(), "Description", 1000),
            normalizeTags(request.tags()),
            owner
        );

        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    public ProductResponse findById(Long id) {
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product existing = getProductOrThrow(id);
        SellerProfile owner = getOwnerOrThrow(request.ownerId());

        existing.setName(requireNonBlank(request.name(), "Product name", 150));
        existing.setDescription(requireNonBlank(request.description(), "Description", 1000));
        existing.setTags(normalizeTags(request.tags()));
        existing.setOwner(owner);

        Product saved = productRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product existing = getProductOrThrow(id);

        if (request.hasName()) {
            existing.setName(requireNonBlank(request.getName(), "Product name", 150));
        }
        if (request.hasDescription()) {
            existing.setDescription(requireNonBlank(request.getDescription(), "Description", 1000));
        }
        if (request.hasTags()) {
            existing.setTags(normalizeTags(request.getTags()));
        }
        if (request.hasOwnerId()) {
            SellerProfile owner = getOwnerOrThrow(request.getOwnerId());
            existing.setOwner(owner);
        }

        Product saved = productRepository.save(existing);
        return toResponse(saved);
    }

    public List<ProductResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "Tag", 100);
        return productRepository.findDistinctByTag(normalizedTag).stream()
            .map(this::toResponse)
            .toList();
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be a positive number");
        }
        if (!sellerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Seller profile not found: " + ownerId
            );
        }
        return productRepository.findByOwner_Id(ownerId).stream()
            .map(this::toResponse)
            .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product listing not found: " + id
            ));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID must be a positive number");
        }
        return sellerProfileRepository.findById(ownerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Seller profile not found: " + ownerId
            ));
    }

    private String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                fieldName + " must not be null or blank"
            );
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                fieldName + " must be at most " + maxLength + " characters"
            );
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not be null");
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String rawTag : rawTags) {
            String trimmed = requireNonBlank(rawTag, "Tag", 100);
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lower)) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            List.copyOf(product.getTags()),
            product.getOwner().getId()
        );
    }
}
