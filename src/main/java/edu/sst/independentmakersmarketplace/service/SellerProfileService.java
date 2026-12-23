package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, null);

        SellerProfile profile = new SellerProfile(
            requireNonBlank(request.shopName(), "Shop name", 150),
            normalizedEmail,
            requireNonBlank(request.description(), "Description", 1000),
            normalizeTags(request.tags())
        );

        SellerProfile saved = sellerProfileRepository.save(profile);
        return toResponse(saved);
    }

    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile existing = getProfileOrThrow(id);
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, existing.getId());

        existing.setShopName(requireNonBlank(request.shopName(), "Shop name", 150));
        existing.setEmail(normalizedEmail);
        existing.setDescription(requireNonBlank(request.description(), "Description", 1000));
        existing.setTags(normalizeTags(request.tags()));

        SellerProfile saved = sellerProfileRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile existing = getProfileOrThrow(id);

        if (request.hasShopName()) {
            existing.setShopName(requireNonBlank(request.getShopName(), "Shop name", 150));
        }
        if (request.hasEmail()) {
            String normalizedEmail = normalizeEmail(request.getEmail());
            ensureEmailAvailable(normalizedEmail, existing.getId());
            existing.setEmail(normalizedEmail);
        }
        if (request.hasDescription()) {
            existing.setDescription(requireNonBlank(request.getDescription(), "Description", 1000));
        }
        if (request.hasTags()) {
            existing.setTags(normalizeTags(request.getTags()));
        }

        SellerProfile saved = sellerProfileRepository.save(existing);
        return toResponse(saved);
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "Tag", 100);
        return sellerProfileRepository.findDistinctByTag(normalizedTag).stream()
            .map(this::toResponse)
            .toList();
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Seller profile not found: " + id
            ));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        Optional<SellerProfile> existingByEmail = sellerProfileRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingByEmail.isPresent()) {
            Long foundId = existingByEmail.get().getId();
            if (currentProfileId == null || !currentProfileId.equals(foundId)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A seller profile with that contact email already exists"
                );
            }
        }
    }

    private String normalizeEmail(String email) {
        return requireNonBlank(email, "Email", 254).toLowerCase(Locale.ROOT);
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

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
            profile.getId(),
            profile.getShopName(),
            profile.getEmail(),
            profile.getDescription(),
            List.copyOf(profile.getTags())
        );
    }
}
