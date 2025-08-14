package com.example.service;

import com.example.repository.EmployeesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class SalaryService {

    @Autowired
    private EmployeesRepository employeesRepository;

    @Transactional(transactionManager="txManager")
    public void paySalary(Long empId, BigDecimal amount) throws Exception {
        try {
            employeesRepository.updateEmployeeBalance(empId, amount);
            employeesRepository.insertPayment(empId, amount);
        } catch(Exception e){
            throw e;
        }
    }
}
