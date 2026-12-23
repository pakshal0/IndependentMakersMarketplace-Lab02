package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository repository;

    public SellerProfileService(SellerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        checkEmailIsFree(email, null);

        SellerProfile profile = new SellerProfile();
        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    public List<SellerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        checkEmailIsFree(email, id);

        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getProfile(id);

        // Check the email before changing anything
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            checkEmailIsFree(email, id);
            profile.setEmail(email);
        }
        if (request.shopName() != null) {
            profile.setShopName(request.shopName().trim());
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            profile.setTags(Tags.normalize(request.tags()));
        }
        return save(profile);
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(Tags.requireSearchTag(tag)).stream().map(this::toResponse).toList();
    }

    private SellerProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile " + id + " not found"));
    }

    private void checkEmailIsFree(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(currentId))
                .ifPresent(other -> {
                    throw emailConflict();
                });
    }

    // Two requests can pass checkEmailIsFree together; the unique constraint stops the second one
    private SellerProfileResponse save(SellerProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getEmail(),
                profile.getDescription(), Tags.sorted(profile.getTags()));
    }
}
