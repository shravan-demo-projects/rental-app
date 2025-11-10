package com.rental.entity;

public enum Role {
	
	USER("USER"),
	
    ADMIN("ADMIN"),
	
	SUPER_ADMIN("SUPER_ADMIN"),
	
	STORE_MANAGER("STORE_MANAGER"),
	
	CONTRACTOR("CONTRACTOR"),
	
	DRIVER("DRIVER"),
	
	CUSTOMER_SUPPORT("CUSTOMER_SUPPORT");
	
    private final String name;

   Role(String name) {
	        this.name = name;
   }
  
   public String getName() {
	        return name;
  }
}
