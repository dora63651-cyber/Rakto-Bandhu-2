package com.example.domain

enum class BloodGroup(val code: String) {
    A_POS("A+"),
    A_NEG("A-"),
    B_POS("B+"),
    B_NEG("B-"),
    AB_POS("AB+"),
    AB_NEG("AB-"),
    O_POS("O+"),
    O_NEG("O-");

    companion object {
        fun fromCode(raw: String): BloodGroup =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name == raw } ?: O_POS
    }
}

enum class DonorAvailability(val bn: String, val en: String) {
    AVAILABLE("উপলব্ধ", "Available"),
    TEMPORARILY_UNAVAILABLE("সাময়িক অনুপলব্ধ", "Temporarily Unavailable"),
    NOT_AVAILABLE("উপলব্ধ নন", "Not Available");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): DonorAvailability =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class RequestStatus(val bn: String, val en: String) {
    PENDING("অপেক্ষমান", "Pending"),
    SEARCHING("দাতা খোঁজা হচ্ছে", "Searching for Donors"),
    DONOR_FOUND("দাতা পাওয়া গেছে", "Donor Found"),
    COMPLETED("সম্পন্ন", "Completed"),
    CANCELLED("বাতিল", "Cancelled");

    fun label(isBn: Boolean): String = if (isBn) bn else en
    fun isTerminal(): Boolean = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromNameSafe(raw: String): RequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class EmergencyPriority(val bn: String, val en: String) {
    CRITICAL("অতি জরুরি", "Critical"),
    HIGH("জরুরি", "High"),
    NORMAL("সাধারণ", "Normal");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): EmergencyPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class DonorResponseStatus(val bn: String, val en: String) {
    ACCEPTED("সম্মত", "Accepted"),
    DECLINED("অসম্মত", "Declined"),
    DONATION_CONFIRMED("রক্তদান নিশ্চিত", "Donation Confirmed"),
    VERIFIED("যাচাইকৃত", "Verified");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): DonorResponseStatus =
            entries.firstOrNull { it.name == raw } ?: ACCEPTED
    }
}

enum class UserRole(val bn: String, val en: String) {
    USER("ব্যবহারকারী", "User"),
    VOLUNTEER("স্বেচ্ছাসেবক", "Volunteer"),
    ADMIN("অ্যাডমিন", "Admin"),
    SUPER_ADMIN("সুপার অ্যাডমিন", "Super Admin");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class ActivityCategory(val bn: String, val en: String) {
    BLOOD_CAMPAIGN("রক্তদান ক্যাম্পেইন", "Blood Donation Campaign"),
    FOOD_DISTRIBUTION("খাদ্য বিতরণ", "Food Distribution"),
    EMERGENCY_RELIEF("জরুরি ত্রাণ", "Emergency Relief"),
    WINTER_CLOTHING("শীতবস্ত্র বিতরণ", "Winter Clothing"),
    AWARENESS("সচেতনতা কর্মসূচি", "Social Awareness"),
    COMMUNITY_ASSISTANCE("সমাজসেবা", "Community Assistance");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): ActivityCategory =
            entries.firstOrNull { it.name == raw } ?: BLOOD_CAMPAIGN
    }
}

enum class ActivityStatus(val bn: String, val en: String) {
    UPCOMING("আসন্ন", "Upcoming"),
    ONGOING("চলমান", "Ongoing"),
    COMPLETED("সম্পন্ন", "Completed"),
    CANCELLED("বাতিল", "Cancelled");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): ActivityStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class VolunteerStatus(val bn: String, val en: String) {
    PENDING("অনুমোদনের অপেক্ষায়", "Pending Approval"),
    APPROVED("অনুমোদিত", "Approved"),
    SUSPENDED("স্থগিত", "Suspended");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): VolunteerStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NoticeCategory(val bn: String, val en: String) {
    EMERGENCY("জরুরি ঘোষণা", "Emergency"),
    BLOOD("রক্তদান", "Blood Donation"),
    EVENT("ইভেন্ট", "Event"),
    VOLUNTEER("স্বেচ্ছাসেবক", "Volunteer"),
    GENERAL("সাধারণ", "General");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): NoticeCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class ContributionStatus(val bn: String, val en: String) {
    PENDING("যাচাইয়ের অপেক্ষায়", "Pending Verification"),
    VERIFIED("যাচাইকৃত", "Verified"),
    REJECTED("প্রত্যাখ্যাত", "Rejected");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): ContributionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationType(val bn: String, val en: String) {
    BLOOD_REQUEST("নতুন রক্তের অনুরোধ", "Blood Request"),
    DONOR_RESPONSE("দাতার সাড়া", "Donor Response"),
    STATUS_CHANGE("অবস্থার পরিবর্তন", "Status Change"),
    EMERGENCY("জরুরি ঘোষণা", "Emergency"),
    NOTICE("নতুন নোটিশ", "Notice"),
    EVENT("আসন্ন ইভেন্ট", "Event"),
    VOLUNTEER("স্বেচ্ছাসেবক দায়িত্ব", "Volunteer Assignment");

    fun label(isBn: Boolean): String = if (isBn) bn else en

    companion object {
        fun fromNameSafe(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: NOTICE
    }
}
