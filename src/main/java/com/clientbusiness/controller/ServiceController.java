package com.clientbusiness.controller;

import com.clientbusiness.dto.ApiMessage;
import com.clientbusiness.dto.ServiceRequest;
import com.clientbusiness.exception.ApiException;
import com.clientbusiness.model.Offering;
import com.clientbusiness.model.ServiceCategory;
import com.clientbusiness.repository.ServiceCategoryRepository;
import com.clientbusiness.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.util.List;

/**
 * Viewing services requires a logged-in user. Adding / deleting requires an admin.
 */
@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceCategoryRepository repo;
    private final AuthService auth;

    public ServiceController(ServiceCategoryRepository repo, AuthService auth) {
        this.repo = repo;
        this.auth = auth;
    }

    @GetMapping
    public List<ServiceCategory> all(@RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireUser(header);
        return repo.findAllByOrderByDisplayOrderAsc();
    }

    @GetMapping("/{slug}")
    public ServiceCategory one(@PathVariable String slug,
                               @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireUser(header);
        return repo.findBySlug(slug)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Service not found."));
    }

    @PostMapping
    public ResponseEntity<ServiceCategory> create(@Valid @RequestBody ServiceRequest req,
                                                  @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);

        String base = slugify(req.name());
        if (base.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Service name must contain letters or numbers.");
        }
        if (repo.findBySlug(base).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "A service with this name already exists.");
        }

        ServiceCategory s = new ServiceCategory();
        s.setSlug(base);
        s.setName(req.name().trim());
        s.setHeading(blank(req.heading()) ? req.name().trim() + " Services" : req.heading().trim());
        s.setSummary(req.summary().trim());
        s.setIntro(blank(req.intro()) ? req.summary().trim() : req.intro().trim());
        s.setDisplayOrder(repo.findAll().stream().mapToInt(ServiceCategory::getDisplayOrder).max().orElse(-1) + 1);
        if (req.offerings() != null) {
            for (ServiceRequest.OfferingRequest o : req.offerings()) {
                s.getOfferings().add(new Offering(o.title().trim(), o.description() == null ? "" : o.description().trim(), o.price()));
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(s));
    }


    @PutMapping("/{slug}/offering-price")
    public ServiceCategory updateOfferingPrice(@PathVariable String slug, @RequestBody java.util.Map<String,Object> body,
            @RequestHeader(value="Authorization",required=false) String header) {
        auth.requireAdmin(header);
        ServiceCategory service=repo.findBySlug(slug).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Service not found."));
        String title=String.valueOf(body.getOrDefault("title", ""));
        double price;
        try { price=Double.parseDouble(String.valueOf(body.getOrDefault("price", ""))); }
        catch(Exception e){ throw new ApiException(HttpStatus.BAD_REQUEST,"Enter a valid price."); }
        if(price<0 || !Double.isFinite(price)) throw new ApiException(HttpStatus.BAD_REQUEST,"Price cannot be negative.");
        Offering offering=service.getOfferings().stream().filter(o->o.getTitle().equals(title)).findFirst().orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Offering not found."));
        offering.setPrice(price); return repo.save(service);
    }

    @DeleteMapping("/{id}")
    public ApiMessage delete(@PathVariable Long id,
                             @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        if (!repo.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Service not found.");
        }
        repo.deleteById(id);
        return new ApiMessage("Service deleted.");
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String slugify(String name) {
        String n = Normalizer.normalize(name.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
    }
}
