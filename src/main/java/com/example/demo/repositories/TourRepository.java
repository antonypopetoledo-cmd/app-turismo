package com.example.demo.repositories;

import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

    long countBySupplier_Id(Long supplierId);

    long countBySupplier_IdAndApprovalState(Long supplierId, Tour.ApprovalState approvalState);
    
    boolean existsByTitleAndSupplier(String title, Supplier supplier);
}
