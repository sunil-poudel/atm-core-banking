package com.atm.cbs.posting.repository;

import com.atm.cbs.posting.domain.PostingLeg;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PostingLegRepository extends JpaRepository<PostingLeg, Long> {
    List<PostingLeg> findByJournalEntryId(Long journalEntryId);

    List<PostingLeg> findByAccountId(Long accountId);

    List<PostingLeg> findByGlAccountNumber(String glAccountNumber);

    @Query("SELECT pl.glAccountNumber, pl.direction, SUM(pl.amount) "
            + "FROM PostingLeg pl JOIN pl.journalEntry je "
            + "WHERE je.businessDate <= :asOfDate "
            + "GROUP BY pl.glAccountNumber, pl.direction")
    List<Object[]> sumAmountByGlAccountAndDirectionAsOfDate(@Param("asOfDate") LocalDate asOfDate);

    @Query("SELECT pl.glAccountNumber, pl.direction, SUM(pl.amount) "
            + "FROM PostingLeg pl JOIN pl.journalEntry je "
            + "WHERE je.businessDate >= :fromDate AND je.businessDate <= :toDate "
            + "GROUP BY pl.glAccountNumber, pl.direction")
    List<Object[]> sumAmountByGlAccountAndDirectionBetweenDates(
            @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @Query("SELECT pl.direction, SUM(pl.amount) "
            + "FROM PostingLeg pl JOIN pl.journalEntry je "
            + "WHERE pl.glAccountNumber = :glAccountNumber AND je.businessDate <= :asOfDate "
            + "GROUP BY pl.direction")
    List<Object[]> sumAmountByGlAccountAsOfDate(
            @Param("glAccountNumber") String glAccountNumber, @Param("asOfDate") LocalDate asOfDate);

    @Query("SELECT pl.direction, SUM(pl.amount) "
            + "FROM PostingLeg pl "
            + "WHERE pl.accountId = :accountId "
            + "GROUP BY pl.direction")
    List<Object[]> sumAmountByAccountIdAndDirection(@Param("accountId") Long accountId);
}
