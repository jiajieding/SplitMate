package splitmate.model;

import java.math.BigDecimal;
import java.util.List;

public record SettlementPlan(
	BigDecimal myBalance,
    int directPairCount,
    int simplifiedCount,
    List<Payment> pendingTransfers,
    List<Payment> settledPayments
)
{
	
}
