//package com.rental.dto;
//
//import lombok.Builder;
//
//@Builder
//public class StripeResponse {
//
//    private String status;
//    private String message;
//    private String sessionId;
//    private String sessionUrl;
//	public String getStatus() {
//		return status;
//	}
//	public void setStatus(String status) {
//		this.status = status;
//	}
//	public String getMessage() {
//		return message;
//	}
//	public void setMessage(String message) {
//		this.message = message;
//	}
//	public String getSessionId() {
//		return sessionId;
//	}
//	public void setSessionId(String sessionId) {
//		this.sessionId = sessionId;
//	}
//	public String getSessionUrl() {
//		return sessionUrl;
//	}
//	public void setSessionUrl(String sessionUrl) {
//		this.sessionUrl = sessionUrl;
//	}
//    
//}

package com.rental.dto;

public class StripeResponse {
	
    private final String status;
    private final String message;
    private final String sessionId;
    private final String sessionUrl;

    // ─────────── private ctor used by Builder ───────
    private StripeResponse(Builder builder) {
        this.status     = builder.status;
        this.message    = builder.message;
        this.sessionId  = builder.sessionId;
        this.sessionUrl = builder.sessionUrl;
    }

    // ────────────────── getters ─────────────────────
    public String getStatus()     { return status; }
    public String getMessage()    { return message; }
    public String getSessionId()  { return sessionId; }
    public String getSessionUrl() { return sessionUrl; }

    // ──────────── builder entry point ───────────────
    public static Builder builder() {
        return new Builder();
    }

    // ──────────────── the Builder ───────────────────
    public static class Builder {
        private String status;
        private String message;
        private String sessionId;
        private String sessionUrl;

        /* “with” methods */
        public Builder status(String status) {
            this.status = status;
            return this;
        }
        public Builder message(String message) {
            this.message = message;
            return this;
        }
        public Builder sessionId(String sessionId) {
            this.sessionId = sessionId;
            return this;
        }
        public Builder sessionUrl(String sessionUrl) {
            this.sessionUrl = sessionUrl;
            return this;
        }

        /* final build */
        public StripeResponse build() {
            return new StripeResponse(this);
        }
    }
}
