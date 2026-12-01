package com.example.demo.repositories;

import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TourRepository extends JpaRepository<Tour, Long>  {
    /*
    @Query("""          
           SELECT new TourCardDTO(l.name, t.title, t.totalPrice)
           FORM Tour t
           JOIN t.location l
           WHERE t.isVisible = true
           AND t.approvalState = 'APROBADO'
    """)
    Page<TourCardDTO> findAllCards(Pageable pageable);
*/
    Page<Tour> findByApprovalStateAndIsVisibleTrue(Tour.ApprovalState approvalState, Pageable pageable);

    @Query("select tour from Tour tour join fetch tour.location where tour.supplier.id = :supplierId order by tour.creationDate desc")
    List<Tour> findToursForSupplier(@Param("supplierId") Long supplierId);

    Optional<Tour> findByIdAndSupplier_User_Email(Long id, String correo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tour t where t.id = :id")
    Optional<Tour> buscarParaActualizar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tour t where t.id = :id and t.supplier.id in (select p.id from Supplier p where p.user.email = :correo)")
    Optional<Tour> buscarPropioParaActualizar(@Param("id") Long id, @Param("correo") String correo);

    long countBySupplier_Id(Long supplierId);

    long countBySupplier_IdAndApprovalState(Long supplierId, Tour.ApprovalState approvalState);
    
    boolean existsByTitleAndSupplier(String title, Supplier supplier);
}
