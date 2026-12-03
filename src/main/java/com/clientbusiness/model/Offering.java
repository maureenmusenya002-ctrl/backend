package com.clientbusiness.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One card on a service detail page (e.g. "Spiral Binding"). */
@Embeddable
public class Offering {

    private String title;

    @Column(length = 1000)
    private String description;
    private double price;

    public Offering() {}
    public Offering(String title, String description) {
        this.title = title;
        this.description = description;
    }
    public Offering(String title, String description, double price) { this.title=title; this.description=description; this.price=price; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public void setDescription(String description) { this.description = description; }
}
