package com.rental.dto;

/**
 * Response from /auth/2fa/init
 * Frontend shows qrImageDataUri as an <img src="..."/>
 * and may also display manualSecret for fallback entry.
 */
public class TwoFactorInitResponse {

    private String manualSecret;   
    private String qrImageDataUri; 
    private String message;

    public TwoFactorInitResponse() {}

    public TwoFactorInitResponse(String manualSecret,
                                 String qrImageDataUri,
                                 String message) {
        this.manualSecret = manualSecret;
        this.qrImageDataUri = qrImageDataUri;
        this.message = message;
    }

    public String getManualSecret() { return manualSecret; }
    public void setManualSecret(String manualSecret) { this.manualSecret = manualSecret; }

    public String getQrImageDataUri() { return qrImageDataUri; }
    public void setQrImageDataUri(String qrImageDataUri) { this.qrImageDataUri = qrImageDataUri; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
