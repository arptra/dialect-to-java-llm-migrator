package com.example.repository;

import org.springframework.stereotype.Repository;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Repository
public class EmployeesRepository {
    
    private final DataSource dataSource;

    public EmployeesRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void updateEmployeeBalance(Long empId, BigDecimal amount) {
        String sql = "UPDATE employees SET balance = balance + ? WHERE id = ?";
        
        Map<String, Object> params = new HashMap<>();
        params.put("amount", amount);
        params.put("emp_id", empId);
        
        jdbcTemplate.update(sql, params);
    }

    public void insertPayment(Long empId, BigDecimal amount) {
        String sql = "INSERT INTO payments(emp_id, amount, paid_at) VALUES(?, ?, NOW())";
        
        Map<String, Object> params = new HashMap<>();
        params.put("emp_id", empId);
        params.put("amount", amount);
        
        jdbcTemplate.update(sql, params);
    }
}

