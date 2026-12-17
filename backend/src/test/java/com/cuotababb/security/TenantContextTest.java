package com.cuotababb.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.cuotababb.exceptions.UUIDNullException;

public class TenantContextTest {
	
	@BeforeEach
	@AfterEach
	void clean() {
		TenantContext.clean();
	}
	
	@Test
	void save(){
		
		UUID id=UUID.randomUUID();
		
		TenantContext.save(id);
		
		assertEquals(id, TenantContext.obtain());
	}
	
	@Test
	void saveNull(){
				
		assertThrows(UUIDNullException.class,()-> TenantContext.save(null));
	}
	
	@Test
	void demand(){
		
		UUID id=UUID.randomUUID();
		
		TenantContext.save(id);
		
		UUID demandId=TenantContext.demand();
		
		assertEquals(id, demandId);
	}
	
	@Test
	void demandNull(){
				
		assertThrows(UUIDNullException.class,()-> TenantContext.demand());

	}
	
	@Test
	void cleanId(){
				
		UUID id=UUID.randomUUID();
		
		TenantContext.save(id);
		
		assertEquals(id, TenantContext.obtain());
		
		TenantContext.clean();
		
		assertNull(TenantContext.obtain());
	}
	
}
