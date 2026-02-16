# Part 3: Database Testing - Employee Management System

## Database Schema

### Tables Overview

#### 1. Employee Table
```sql
CREATE TABLE Employee (
    EmployeeID INT PRIMARY KEY AUTO_INCREMENT,
    FirstName VARCHAR(50) NOT NULL,
    LastName VARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL UNIQUE,
    DepartmentID INT,
    Salary DECIMAL(10, 2),
    HireDate DATE NOT NULL,
    FOREIGN KEY (DepartmentID) REFERENCES Department(DepartmentID)
);
```

#### 2. Department Table
```sql
CREATE TABLE Department (
    DepartmentID INT PRIMARY KEY AUTO_INCREMENT,
    DepartmentName VARCHAR(100) NOT NULL UNIQUE
);
```

#### 3. AuditLog Table
```sql
CREATE TABLE AuditLog (
    LogID INT PRIMARY KEY AUTO_INCREMENT,
    EmployeeID INT,
    ChangeType ENUM('INSERT', 'UPDATE', 'DELETE') NOT NULL,
    ChangedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (EmployeeID) REFERENCES Employee(EmployeeID)
);
```

## Business Rules Requirements

### Critical Business Rules to Verify

1. **Email Uniqueness Constraint**
   - **Rule**: No two employees can have the same email address
   - **Impact**: Prevents duplicate employee records and ensures unique identification
   - **Validation**: Database constraint + application-level validation

2. **Referential Integrity - Department**
   - **Rule**: Every employee must belong to a valid department that exists in the Department table
   - **Impact**: Prevents orphan employee records and maintains data consistency
   - **Validation**: Foreign key constraint

3. **Salary Validation**
   - **Rule**: Employee salary must be positive and within reasonable bounds (e.g., $1 - $1,000,000)
   - **Impact**: Ensures data quality and prevents invalid salary entries
   - **Validation**: CHECK constraint or application-level validation

4. **Audit Trail Completeness**
   - **Rule**: Every INSERT, UPDATE, or DELETE operation on Employee table must create a corresponding AuditLog entry
   - **Impact**: Ensures complete audit trail for compliance and tracking
   - **Validation**: Database triggers + periodic audit log verification

5. **Email Format Validation**
   - **Rule**: Email addresses must follow standard email format (user@domain.ext)
   - **Impact**: Ensures valid communication channels
   - **Validation**: Regex validation at application and database level

6. **Hire Date Constraint**
   - **Rule**: HireDate cannot be in the future
   - **Impact**: Prevents invalid data entry
   - **Validation**: CHECK constraint (HireDate <= CURRENT_DATE)

7. **Department Name Uniqueness**
   - **Rule**: Department names must be unique
   - **Impact**: Prevents duplicate departments
   - **Validation**: UNIQUE constraint on DepartmentName

## Test Design and SQL Queries

### Test Case 1: Data Integrity - Check for Orphan Records

**Objective**: Verify no employees exist without a valid department

**SQL Query**:
```sql
-- Find employees with invalid/non-existent DepartmentID
SELECT 
    e.EmployeeID,
    e.FirstName,
    e.LastName,
    e.Email,
    e.DepartmentID
FROM 
    Employee e
LEFT JOIN 
    Department d ON e.DepartmentID = d.DepartmentID
WHERE 
    d.DepartmentID IS NULL
    AND e.DepartmentID IS NOT NULL;
```

**Expected Result**: 0 rows (no orphan records)

**Test Case Documentation**:
- **Test ID**: DB-TC-001
- **Priority**: High
- **Type**: Data Integrity
- **Expected**: Query returns no results
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

### Test Case 2: Data Validation - Email Format Validation

**Objective**: Ensure all email addresses follow correct format

**SQL Query**:
```sql
-- Find emails that don't match standard email pattern
SELECT 
    EmployeeID,
    FirstName,
    LastName,
    Email
FROM 
    Employee
WHERE 
    Email NOT REGEXP '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$'
    OR Email IS NULL
    OR Email = '';
```

**Expected Result**: 0 rows (all emails properly formatted)

**Test Case Documentation**:
- **Test ID**: DB-TC-002
- **Priority**: Medium
- **Type**: Data Validation
- **Expected**: Query returns no results
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

### Test Case 3: Business Rule - Email Uniqueness

**Objective**: Verify no duplicate email addresses exist

**SQL Query**:
```sql
-- Find duplicate email addresses
SELECT 
    Email,
    COUNT(*) as DuplicateCount,
    GROUP_CONCAT(EmployeeID) as EmployeeIDs
FROM 
    Employee
GROUP BY 
    Email
HAVING 
    COUNT(*) > 1;
```

**Expected Result**: 0 rows (no duplicate emails)

**Test Case Documentation**:
- **Test ID**: DB-TC-003
- **Priority**: Critical
- **Type**: Business Rule Validation
- **Expected**: Query returns no results
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

### Test Case 4: Referential Integrity - Department Existence

**Objective**: Verify all departments referenced in Employee table exist in Department table

**SQL Query**:
```sql
-- Check if all department IDs in Employee exist in Department
SELECT DISTINCT
    e.DepartmentID,
    COUNT(e.EmployeeID) as EmployeeCount
FROM 
    Employee e
WHERE 
    e.DepartmentID NOT IN (SELECT DepartmentID FROM Department)
    AND e.DepartmentID IS NOT NULL
GROUP BY 
    e.DepartmentID;
```

**Expected Result**: 0 rows (all departments exist)

**Alternative comprehensive check**:
```sql
-- More detailed check with employee information
SELECT 
    e.EmployeeID,
    e.FirstName,
    e.LastName,
    e.DepartmentID,
    'Department does not exist' as Issue
FROM 
    Employee e
WHERE 
    NOT EXISTS (
        SELECT 1 
        FROM Department d 
        WHERE d.DepartmentID = e.DepartmentID
    )
    AND e.DepartmentID IS NOT NULL;
```

**Test Case Documentation**:
- **Test ID**: DB-TC-004
- **Priority**: High
- **Type**: Referential Integrity
- **Expected**: Query returns no results
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

### Test Case 5: Audit Log Verification

**Objective**: Verify every employee change is reflected in AuditLog

**SQL Query**:
```sql
-- Check for employees without any audit log entries
-- (Assumes at least INSERT should be logged)
SELECT 
    e.EmployeeID,
    e.FirstName,
    e.LastName,
    e.HireDate,
    'No audit log entry found' as Issue
FROM 
    Employee e
WHERE 
    NOT EXISTS (
        SELECT 1 
        FROM AuditLog al 
        WHERE al.EmployeeID = e.EmployeeID
    );
```

**Expected Result**: 0 rows (all employees have audit logs)

**Additional verification - Check audit log completeness**:
```sql
-- Verify audit log has entries for each employee operation
SELECT 
    al.EmployeeID,
    e.FirstName,
    e.LastName,
    COUNT(al.LogID) as AuditLogCount,
    GROUP_CONCAT(DISTINCT al.ChangeType) as ChangeTypes,
    MAX(al.ChangedAt) as LastChange
FROM 
    AuditLog al
JOIN 
    Employee e ON al.EmployeeID = e.EmployeeID
GROUP BY 
    al.EmployeeID, e.FirstName, e.LastName
ORDER BY 
    LastChange DESC;
```

**Test Case Documentation**:
- **Test ID**: DB-TC-005
- **Priority**: High
- **Type**: Audit Trail Validation
- **Expected**: Every employee has at least one audit log entry (INSERT)
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

## Additional Validation Queries

### Test Case 6: Salary Range Validation

**SQL Query**:
```sql
-- Check for invalid salary values
SELECT 
    EmployeeID,
    FirstName,
    LastName,
    Salary,
    CASE 
        WHEN Salary IS NULL THEN 'Salary is NULL'
        WHEN Salary <= 0 THEN 'Salary is zero or negative'
        WHEN Salary > 1000000 THEN 'Salary exceeds maximum'
        ELSE 'Invalid salary'
    END as Issue
FROM 
    Employee
WHERE 
    Salary IS NULL 
    OR Salary <= 0 
    OR Salary > 1000000;
```

**Expected Result**: 0 rows

---

### Test Case 7: Future Hire Date Check

**SQL Query**:
```sql
-- Find employees with future hire dates
SELECT 
    EmployeeID,
    FirstName,
    LastName,
    HireDate,
    CURRENT_DATE as Today,
    DATEDIFF(HireDate, CURRENT_DATE) as DaysInFuture
FROM 
    Employee
WHERE 
    HireDate > CURRENT_DATE;
```

**Expected Result**: 0 rows

---

### Test Case 8: Null Value Validation

**SQL Query**:
```sql
-- Check for NULL values in required fields
SELECT 
    EmployeeID,
    CASE 
        WHEN FirstName IS NULL THEN 'FirstName is NULL'
        WHEN LastName IS NULL THEN 'LastName is NULL'
        WHEN Email IS NULL THEN 'Email is NULL'
        WHEN HireDate IS NULL THEN 'HireDate is NULL'
    END as Issue
FROM 
    Employee
WHERE 
    FirstName IS NULL 
    OR LastName IS NULL 
    OR Email IS NULL 
    OR HireDate IS NULL;
```

**Expected Result**: 0 rows

---

## Stored Procedure Testing

### Stored Procedure: sp_UpdateEmployeeSalary

**Procedure Definition**:
```sql
DELIMITER //

CREATE PROCEDURE sp_UpdateEmployeeSalary(
    IN p_EmployeeID INT,
    IN p_NewSalary DECIMAL(10, 2)
)
BEGIN
    DECLARE old_salary DECIMAL(10, 2);
    
    -- Get current salary
    SELECT Salary INTO old_salary 
    FROM Employee 
    WHERE EmployeeID = p_EmployeeID;
    
    -- Update salary
    UPDATE Employee 
    SET Salary = p_NewSalary 
    WHERE EmployeeID = p_EmployeeID;
    
    -- Create audit log entry
    INSERT INTO AuditLog (EmployeeID, ChangeType, ChangedAt)
    VALUES (p_EmployeeID, 'UPDATE', NOW());
    
END //

DELIMITER ;
```

### Test Case 9: Stored Procedure - Salary Update with Audit Log

**Objective**: Verify sp_UpdateEmployeeSalary correctly updates salary and creates audit log

**Test Steps**:

1. **Pre-condition Check**:
```sql
-- Get current state before update
SELECT 
    EmployeeID,
    FirstName,
    LastName,
    Salary as CurrentSalary,
    (SELECT COUNT(*) FROM AuditLog WHERE EmployeeID = 1) as AuditLogCount
FROM 
    Employee
WHERE 
    EmployeeID = 1;
```

2. **Execute Stored Procedure**:
```sql
CALL sp_UpdateEmployeeSalary(1, 75000.00);
```

3. **Verify Salary Update**:
```sql
-- Verify salary was updated correctly
SELECT 
    EmployeeID,
    FirstName,
    LastName,
    Salary as UpdatedSalary
FROM 
    Employee
WHERE 
    EmployeeID = 1;
```

**Expected Result**: Salary should be 75000.00

4. **Verify Audit Log Entry**:
```sql
-- Verify audit log was created
SELECT 
    LogID,
    EmployeeID,
    ChangeType,
    ChangedAt
FROM 
    AuditLog
WHERE 
    EmployeeID = 1
ORDER BY 
    ChangedAt DESC
LIMIT 1;
```

**Expected Results**:
- ChangeType should be 'UPDATE'
- ChangedAt timestamp should be recent (within last minute)
- New audit log entry should exist

5. **Complete Validation**:
```sql
-- Comprehensive validation combining both checks
SELECT 
    e.EmployeeID,
    e.Salary as CurrentSalary,
    al.ChangeType,
    al.ChangedAt,
    CASE 
        WHEN e.Salary = 75000.00 AND al.ChangeType = 'UPDATE' 
        THEN 'PASS' 
        ELSE 'FAIL' 
    END as TestResult
FROM 
    Employee e
JOIN 
    (SELECT * FROM AuditLog 
     WHERE EmployeeID = 1 
     ORDER BY ChangedAt DESC 
     LIMIT 1) al ON e.EmployeeID = al.EmployeeID
WHERE 
    e.EmployeeID = 1;
```

**Test Case Documentation**:
- **Test ID**: DB-TC-009
- **Priority**: Critical
- **Type**: Stored Procedure Validation
- **Expected**: 
  - Salary updated to 75000.00
  - Audit log entry created with ChangeType = 'UPDATE'
  - Timestamp within last minute
- **Actual**: [To be filled after execution]
- **Status**: [Pass/Fail]

---

## Bug Report Template

### Bug Report: [Bug Title]

**Bug ID**: BUG-DB-XXX

**Severity**: Critical / High / Medium / Low

**Priority**: P0 / P1 / P2 / P3

**Status**: Open

**Environment**: MySQL 8.0 / PostgreSQL 14 / SQL Server 2019

**SQL Query Used**:
```sql
-- SQL query that exposed the bug
```

**Steps to Reproduce**:
1. Step 1
2. Step 2
3. Step 3

**Expected Result**: 
[What should happen according to requirements]

**Actual Result**: 
[What actually happened]

**Evidence**:
- Query result screenshot
- Row count
- Specific data examples

**Impact**: 
[Business impact of this bug]

**Suggested Fix**:
[If applicable, suggest how to fix]

---

## Example Bug Reports

### Bug #1: Orphan Employee Records Found

**Bug ID**: BUG-DB-001

**Severity**: High

**Priority**: P1

**SQL Query**:
```sql
SELECT e.EmployeeID, e.FirstName, e.LastName, e.DepartmentID
FROM Employee e
LEFT JOIN Department d ON e.DepartmentID = d.DepartmentID
WHERE d.DepartmentID IS NULL AND e.DepartmentID IS NOT NULL;
```

**Steps to Reproduce**:
1. Execute the orphan records check query
2. Observe results

**Expected Result**: 0 rows returned (no orphan records)

**Actual Result**: 3 rows returned
- EmployeeID 105, DepartmentID 999 (non-existent)
- EmployeeID 207, DepartmentID 888 (non-existent)
- EmployeeID 301, DepartmentID 777 (non-existent)

**Status**: Fail

**Impact**: Data integrity violation. Employees assigned to non-existent departments.

---

### Bug #2: Duplicate Email Addresses

**Bug ID**: BUG-DB-002

**Severity**: Critical

**Priority**: P0

**SQL Query**:
```sql
SELECT Email, COUNT(*) as DuplicateCount, GROUP_CONCAT(EmployeeID) as EmployeeIDs
FROM Employee
GROUP BY Email
HAVING COUNT(*) > 1;
```

**Steps to Reproduce**:
1. Execute duplicate email check query
2. Review results

**Expected Result**: 0 rows (no duplicates)

**Actual Result**: 2 duplicate emails found
- john.doe@company.com (EmployeeIDs: 45, 78)
- sarah.smith@company.com (EmployeeIDs: 102, 156)

**Status**: Fail

**Impact**: Violates uniqueness constraint. Cannot determine which employee account is correct.

---

### Bug #3: Missing Audit Logs

**Bug ID**: BUG-DB-003

**Severity**: High

**Priority**: P1

**SQL Query**:
```sql
SELECT e.EmployeeID, e.FirstName, e.LastName
FROM Employee e
WHERE NOT EXISTS (
    SELECT 1 FROM AuditLog al WHERE al.EmployeeID = e.EmployeeID
);
```

**Steps to Reproduce**:
1. Execute audit log completeness check
2. Check results

**Expected Result**: 0 rows (all employees have audit entries)

**Actual Result**: 12 employees without audit log entries

**Status**: Fail

**Impact**: Audit trail incomplete. Cannot track when these employees were added to the system.

---

## Automation Suggestion

### Recommended Tools and Approaches

#### 1. **DbUnit (Java)**
- **Use Case**: Integration testing with database
- **Pros**: 
  - Integrates with JUnit/TestNG
  - Dataset comparison
  - Database state management
- **Example**:
```java
@Test
public void testNoOrphanRecords() {
    String query = "SELECT COUNT(*) FROM Employee e " +
                   "LEFT JOIN Department d ON e.DepartmentID = d.DepartmentID " +
                   "WHERE d.DepartmentID IS NULL";
    int orphanCount = jdbcTemplate.queryForObject(query, Integer.class);
    assertEquals(0, orphanCount, "No orphan records should exist");
}
```

#### 2. **pytest with pytest-postgresql (Python)**
- **Use Case**: Automated database testing with Python
- **Pros**:
  - Easy to write and maintain
  - Excellent reporting
  - Fixture support for test data
- **Example**:
```python
def test_email_uniqueness(db_connection):
    query = """
        SELECT Email, COUNT(*) as count 
        FROM Employee 
        GROUP BY Email 
        HAVING COUNT(*) > 1
    """
    result = db_connection.execute(query).fetchall()
    assert len(result) == 0, f"Duplicate emails found: {result}"
```

#### 3. **Liquibase/Flyway + Automated Tests**
- **Use Case**: Database migration testing
- **Pros**:
  - Version control for database
  - Automated migration testing
  - Rollback capabilities

#### 4. **TestContainers (Java/Node.js/Python)**
- **Use Case**: Database testing with Docker containers
- **Pros**:
  - Isolated test environment
  - Consistent across teams
  - Supports multiple databases
- **Example**:
```java
@Container
static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:14")
    .withDatabaseName("testdb")
    .withUsername("test")
    .withPassword("test");

@Test
void testDatabaseIntegrity() {
    // Run your integrity checks
}
```

#### 5. **Custom Python Script with psycopg2/mysql-connector**
- **Use Case**: Lightweight automated database tests
- **Pros**:
  - Flexible and customizable
  - Can integrate with CI/CD easily
  - Generates custom reports
- **Example**:
```python
import mysql.connector
import sys

def run_data_integrity_tests():
    conn = mysql.connector.connect(
        host="localhost",
        user="test_user",
        password="password",
        database="ems_db"
    )
    cursor = conn.cursor()
    
    tests = [
        ("No Orphan Records", "SELECT COUNT(*) FROM Employee e LEFT JOIN Department d ON e.DepartmentID = d.DepartmentID WHERE d.DepartmentID IS NULL", 0),
        ("No Duplicate Emails", "SELECT COUNT(*) FROM (SELECT Email FROM Employee GROUP BY Email HAVING COUNT(*) > 1) AS dupes", 0),
        ("All Audit Logs Exist", "SELECT COUNT(*) FROM Employee e WHERE NOT EXISTS (SELECT 1 FROM AuditLog al WHERE al.EmployeeID = e.EmployeeID)", 0)
    ]
    
    failed_tests = []
    for test_name, query, expected in tests:
        cursor.execute(query)
        result = cursor.fetchone()[0]
        if result != expected:
            failed_tests.append(f"{test_name}: Expected {expected}, got {result}")
    
    cursor.close()
    conn.close()
    
    if failed_tests:
        print("FAILED TESTS:")
        for failure in failed_tests:
            print(f"  - {failure}")
        sys.exit(1)
    else:
        print("All tests passed!")
        sys.exit(0)

if __name__ == "__main__":
    run_data_integrity_tests()
```

### Recommended Approach for This Project

**Hybrid Approach**:
1. **Daily Automated Checks**: Python script (as shown above) running in CI/CD
2. **Integration Tests**: pytest for comprehensive test coverage
3. **Manual Verification**: Complex stored procedures and business logic
4. **Reporting**: Custom HTML reports + GitLab integration

### CI/CD Integration Example

```yaml
# .gitlab-ci.yml for database tests
database_tests:
  stage: test
  image: python:3.9
  services:
    - mysql:8.0
  variables:
    MYSQL_ROOT_PASSWORD: rootpass
    MYSQL_DATABASE: ems_db
  before_script:
    - pip install mysql-connector-python pytest
    - mysql -h mysql -u root -prootpass ems_db < schema.sql
  script:
    - python database_tests.py
    - pytest tests/database/
  artifacts:
    reports:
      junit: test-reports/junit.xml
```

---

## Conclusion

This comprehensive database testing approach ensures:
- ✅ Data integrity is maintained
- ✅ Business rules are enforced
- ✅ Referential integrity constraints work correctly
- ✅ Audit trails are complete and accurate
- ✅ Stored procedures function as expected
- ✅ All tests are documented and repeatable
- ✅ Automation is feasible and scalable
