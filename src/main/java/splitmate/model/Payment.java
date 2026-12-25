package splitmate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Payment(
	int paymentId,
    int houseId,
    int fromUserId,
    String fromUserName,
    int toUserId,
    String toUserName,
    BigDecimal amount,
    String status,
    LocalDateTime paidAt
)
{
	public boolean isPaid() {
        return "PAID".equalsIgnoreCase(status);
    }
}
