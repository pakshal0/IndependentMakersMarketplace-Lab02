package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;
    private final SellerProfileRepository profileRepository;

    public ProductService(ProductRepository repository, SellerProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        Product product = new Product();
        product.setOwner(getOwner(request.ownerId()));
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setTags(Tags.normalize(request.tags()));
        return toResponse(repository.save(product));
    }

    public List<ProductResponse> findAll() {
        return toResponses(repository.findAll(Sort.by("id")));
    }

    public ProductResponse findById(Long id) {
        return toResponse(getProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = getProduct(id);
        product.setOwner(getOwner(request.ownerId()));
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setTags(Tags.normalize(request.tags()));
        return toResponse(repository.save(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = getProduct(id);
        if (request.ownerId() != null) {
            product.setOwner(getOwner(request.ownerId()));
        }
        if (request.name() != null) {
            product.setName(request.name().trim());
        }
        if (request.description() != null) {
            product.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            product.setTags(Tags.normalize(request.tags()));
        }
        return toResponse(repository.save(product));
    }

    public List<ProductResponse> searchByTag(String tag) {
        return toResponses(repository.findDistinctByTag(Tags.requireSearchTag(tag)));
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId); // an unknown owner is a 404, not an empty list
        return toResponses(repository.findByOwner_Id(ownerId));
    }

    private Product getProduct(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + id + " not found"));
    }

    private SellerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile " + ownerId + " not found"));
    }

    private List<ProductResponse> toResponses(List<Product> products) {
        return products.stream().map(this::toResponse).toList();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                Tags.sorted(product.getTags()), product.getOwner().getId());
    }
}
