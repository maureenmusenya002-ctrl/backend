package com.clientbusiness.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "service_categories")
public class ServiceCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    private String name;
    private String heading;

    @Column(length = 1000)
    private String summary;

    @Column(length = 2000)
    private String intro;

    private int displayOrder;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "service_offerings", joinColumns = @JoinColumn(name = "service_id"))
    @OrderColumn(name = "sort_order")
    private List<Offering> offerings = new ArrayList<>();

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getHeading() { return heading; }
    public void setHeading(String heading) { this.heading = heading; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public List<Offering> getOfferings() { return offerings; }
    public void setOfferings(List<Offering> offerings) { this.offerings = offerings; }
}
