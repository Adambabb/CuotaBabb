package com.cuotababb.security;


import java.util.UUID;

import com.cuotababb.exceptions.UUIDNullException;

public final class TenantContext {
	
	 private static final ThreadLocal<UUID> tenantIdThread=new ThreadLocal<>(); 
	 
	 private TenantContext() {}
	 
	 public static void save(UUID tenantId) {
		 
		 if (tenantId==null) {
			 throw new UUIDNullException();
		}
		 
		 tenantIdThread.set(tenantId);
		 
	 }
	 
	 public static UUID obtain() {
		return tenantIdThread.get();
	}
	 
	public static UUID demand() {
		UUID tenantId=tenantIdThread.get();
		if (tenantId==null) {
			throw new UUIDNullException();
		}
		return tenantId;
	}
	
	public static void clean() {
	
		tenantIdThread.remove();
	}
}
