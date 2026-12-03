package com.clientbusiness.config;

import com.clientbusiness.model.Offering;
import com.clientbusiness.model.ServiceCategory;
import com.clientbusiness.repository.ServiceCategoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/** Loads the services shown on the website (from services.json) the first time the app starts. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final ServiceCategoryRepository repo;
    private final ObjectMapper mapper;

    public DataSeeder(ServiceCategoryRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (repo.count() > 0) return;
        try (InputStream in = new ClassPathResource("services.json").getInputStream()) {
            for (JsonNode n : mapper.readTree(in)) {
                ServiceCategory s = new ServiceCategory();
                s.setSlug(n.get("slug").asText());
                s.setName(n.get("name").asText());
                s.setHeading(n.get("heading").asText());
                s.setSummary(n.get("summary").asText());
                s.setIntro(n.get("intro").asText());
                s.setDisplayOrder(n.get("displayOrder").asInt());
                for (JsonNode o : n.get("offerings")) {
                    s.getOfferings().add(new Offering(o.get("title").asText(), o.get("description").asText()));
                }
                repo.save(s);
            }
        }
    }
}
