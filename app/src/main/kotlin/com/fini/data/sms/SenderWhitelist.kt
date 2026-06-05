package com.fini.data.sms

object SenderWhitelist {
    private val FINANCIAL_SENDERS = setOf(
        // HDFC Bank
        "HDFCBK", "HDFC",
        // SBI
        "SBINOD", "SBIINB", "SBI",
        // ICICI Bank
        "ICICIB", "ICICI",
        // Axis Bank
        "AXISBK", "AXIS",
        // Kotak Mahindra
        "KOTAKB", "KOTAK",
        // Punjab National Bank
        "PNBSMS", "PNB",
        // Bank of India
        "BOIIND", "BOI",
        // Canara Bank
        "CANBNK", "CANARABANK",
        // Yes Bank
        "YESBNK", "YESBANK",
        // IndusInd
        "INDBNK", "INDUSIND",
        // IDFC First
        "IDFCBK", "IDFCFB",
        // Federal Bank
        "FEDBK", "FEDERAL",
        // RBL Bank
        "RBLBNK", "RBL",
        // UPI / Wallets
        "PAYTM", "PYTMBK", "PYTMBNK",
        "PHONEPE", "PHPE",
        "GPAY", "GOOGLEPAY",
        "AMAZONPAY", "AMAZON",
        "MOBIKWIK", "MBK",
        // Investments
        "ZRDHA", "ZERODHA",
        "GROWW",
        "UPSTOX",
        "MOTILALOSWAL", "MOTILAL",
        "ANGELONE", "ANGEL",
        "ICICIDIR", "ICICIDIRECT",
        "HDFCSEC",
        "SBISEC",
    )

    fun isFinancialSender(address: String): Boolean {
        val upper = address.uppercase().trim()
        return FINANCIAL_SENDERS.any { upper.contains(it) }
    }
}
