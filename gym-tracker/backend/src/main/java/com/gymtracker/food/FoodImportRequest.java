package com.gymtracker.food;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class FoodImportRequest {

    @NotBlank(message = "External provider is required")
    private String externalProvider;

    @NotBlank(message = "External id or barcode is required")
    @Pattern(regexp = ".*[0-9A-Za-z_-].*", message = "Invalid external id")
    private String externalId;

    @Pattern(regexp = "[0-9]{8,14}", message = "Barcode must be an 8 to 14 digit EAN/UPC")
    private String barcode;

    public String getExternalProvider() { return externalProvider; }
    public void setExternalProvider(String externalProvider) { this.externalProvider = externalProvider; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
}
