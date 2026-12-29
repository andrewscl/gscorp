package com.gscorp.dv1.users.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.gscorp.dv1.enums.UserStatus;
import com.gscorp.dv1.users.infrastructure.projections.UserTableProjection;
import com.gscorp.dv1.users.infrastructure.projections.statistics.RoleUsersSummaryProjection;
import com.gscorp.dv1.users.infrastructure.projections.statistics.UserStatusSummaryProjection;

@Repository
public interface UserRepository extends JpaRepository<User, Long>{

    Optional<User> findByUsername(@Param("username") String username);

    @Query("SELECT u FROM User u")
    List<User> findAllUsers();


    @EntityGraph(attributePaths = {"roles", "clients"})
    Optional<User> findWithRolesAndClientsById(Long id);


    @EntityGraph(attributePaths = {"role", "companies", "clients"})
    @Query("select u from User u")
    List<User> findAllWithCompaniesAndClients();
    
    @Query("""
        SELECT u 
        FROM User u 
        LEFT JOIN FETCH u.companies 
        LEFT JOIN FETCH u.clients
        WHERE u.externalId = :externalId
    """)
    Optional<User> findWithCompaniesAndClientsByExternalId(@Param("externalId") UUID externalId);


    Optional<User> findByPhone(String phone);


    @Query("SELECT u.employee.id FROM User u WHERE u.id = :userId")
    Optional<Long> findEmployeeIdByUserId(@Param("userId") Long userId);


    @Query(
        value = """
            SELECT DISTINCT
                u.id AS id,
                u.username AS username,
                u.mail AS mail,
                u.phone AS phone,
                u.active AS active,
                u.status AS status,
                e.id AS employeeId
            FROM User u
            LEFT JOIN u.employee e
            WHERE
                :q IS NULL
                OR LOWER(u.username) LIKE LOWER(CONCAT('%',:q,'%'))
                OR LOWER(u.mail) LIKE LOWER(CONCAT('%',:q,'%'))
            """
    )
    Page<UserTableProjection> findTableRows(
        @Param("q") String q,
        Pageable pageable
    );

    @Query(
        value = """
            SELECT
                u.id AS id,
                u.externalId AS externalId,
                u.username AS username,
                u.mail AS mail,
                u.phone AS phone,
                u.active AS active,
                u.status AS status,
                e.id AS employeeId,
                r.role AS roleName
            FROM User u
            LEFT JOIN u.employee e
            LEFT JOIN u.role r
            """,
        countQuery = "SELECT COUNT(u.id) FROM User u"
    )
    Page<UserTableProjection> findAllUsersWithEmployee(
        Pageable pageable
    );

    Long countByStatus (UserStatus status);

    Optional<User> findByExternalId (UUID externalId);


    @Query("""
        SELECT 
            COALESCE(SUM(CASE WHEN u.status = 'INVITED' THEN 1 ELSE 0 END), 0L) AS invitedUsersCount,
            COALESCE(SUM(CASE WHEN u.status = 'ACTIVE' THEN 1 ELSE 0 END), 0L) AS activeUsersCount,
            COALESCE(SUM(CASE WHEN u.status = 'INACTIVE' THEN 1 ELSE 0 END), 0L) AS inactiveUsersCount,
            COALESCE(SUM(CASE WHEN u.status = 'EXPIRED' THEN 1 ELSE 0 END), 0L) AS expiredUsersCount,
            COALESCE(SUM(CASE WHEN u.status = 'SUSPENDED' THEN 1 ELSE 0 END), 0L) AS suspendedUsersCount
        FROM User u
    """)
    List<UserStatusSummaryProjection> getUserStatusSummary();

    @Query("""
        SELECT
            r.role AS role,
            COUNT(u.id) AS totalUsers
        FROM User u
        LEFT JOIN u.role r
        GROUP BY r.role
    """)
    List<RoleUsersSummaryProjection> getRoleUsersSummary();

    List<User> findByStatus(UserStatus status);

    boolean existsByUsername (String username);

    @Query("""
        select u from User u
        left join fetch u.role
        left join fetch u.employee
        where u.username = :username
        """)
    Optional<User> findByUsernameWithEmployee(@Param("username") String username);


    @Query("""
        SELECT u 
        FROM User u
        WHERE u.status = :status
            AND u.active = true
            AND ( LOWER(u.username) = LOWER(:identifier)
                OR LOWER(u.mail) = LOWER(:identifier) )
    """)
    List<User> findByUsernameOrEmail(
        @Param("identifier") String identifier,
        @Param("status") UserStatus status
    );

    @Query("""
        SELECT u 
        FROM User u
            JOIN u.employee e
        WHERE e.externalId = :externalId
    """)
    Optional<User> findByEmployeeExternalId(
        @Param("externalId") UUID externalId
    );

    boolean existsByMailIgnoreCaseAndIdNot(String mail, Long id);

}
