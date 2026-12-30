package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomDisabledFill
import com.example.ui.theme.TraomDisabledText
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidGlassTop
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomLiquidSpecularMuted
import com.example.ui.theme.TraomLiquidSpecularBright
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary

const val TRAOM_SUPPORT_EMAIL = "support@traom.in"
const val LEGAL_POLICY_VERSION = "2026.12.v3"

internal fun isLegalConsentVersionCurrent(
  acceptedVersion: String?,
  requiredVersion: String = LEGAL_POLICY_VERSION,
): Boolean = !acceptedVersion.isNullOrBlank() && acceptedVersion == requiredVersion

object LegalConsentStore {
  private const val PREFS_NAME = "traom_legal_consent_prefs"
  private const val KEY_ACCEPTED_VERSION = "accepted_legal_version"
  private const val KEY_ACCEPTED_AT_MS = "accepted_legal_at_ms"

  fun hasAcceptedCurrentVersion(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return isLegalConsentVersionCurrent(prefs.getString(KEY_ACCEPTED_VERSION, null))
  }

  fun markAccepted(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs
      .edit()
      .putString(KEY_ACCEPTED_VERSION, LEGAL_POLICY_VERSION)
      .putLong(KEY_ACCEPTED_AT_MS, System.currentTimeMillis())
      .apply()
  }
}

fun openTraomSupportEmail(
  context: Context,
  subject: String = "TRAOM Support & Legal Inquiry",
) {
  val uri = Uri.parse("mailto:$TRAOM_SUPPORT_EMAIL?subject=${Uri.encode(subject)}")
  val intent = Intent(Intent.ACTION_SENDTO, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  val opened =
    runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  if (!opened) {
    copyTraomSupportEmail(context)
    Toast.makeText(
      context,
      "No email app found — copied $TRAOM_SUPPORT_EMAIL",
      Toast.LENGTH_SHORT,
    ).show()
  }
}

fun copyTraomSupportEmail(context: Context) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  clipboard?.setPrimaryClip(ClipData.newPlainText("TRAOM Support Email", TRAOM_SUPPORT_EMAIL))
  Toast.makeText(context, "Copied $TRAOM_SUPPORT_EMAIL", Toast.LENGTH_SHORT).show()
}

enum class LegalDocumentTab {
  PRIVACY,
  TERMS,
}

private data class LegalClause(
  val number: String,
  val title: String,
  val summary: String,
  val bullets: List<String> = emptyList(),
)

private val PRIVACY_POLICY_CLAUSES: List<LegalClause> =
  listOf(
    LegalClause(
      number = "01",
      title = "Introduction & Scope",
      summary =
        "Welcome to TRAOM. This Privacy Policy explains how TRAOM collects, uses, stores, protects, and deletes your personal information when you install and use the TRAOM Android application and its connected cloud services. By accepting this policy or signing in with Google, you agree to the data practices described below.",
    ),
    LegalClause(
      number = "02",
      title = "Information You Provide Directly",
      summary = "We collect only the information needed to power your trips, safety tools, and traveler profile:",
      bullets =
        listOf(
          "Account & Identity: Google Sign-In provides your display name, email address, Firebase User ID (UID), and your unique TRAOM ID (e.g., TBB-01).",
          "Optional Traveler Profile: Profile photo, cover photo, bio/status, phone number, age, gender, travel style tags, emergency contact, and optional UPI ID for trip settlements (managed via Profile → Edit Profile). Private profile fields (email, phone, UPI ID, emergency contact) are strictly isolated to your account and never exposed to other travelers.",
          "Trip, Direct Chat & Group Data: Trip names, destinations, travel dates, group & 1-on-1 direct chat messages, delivery/seen receipts, message deletion and chat clear preferences, shared expenses, settlement logs, and member invitations.",
          "Explore, Stages & Social Content: Travel Circle connections (follow requests, followers, and following), discoverability preferences, Trip & Story milestone stage tags and XP derived from your trips and stories, saved destinations, custom day-by-day itineraries, saved budget estimates, 24-hour Travel Stories (photos/videos/captions), Community Chat posts, app feedback, and safety reports.",
          "Device Push Token: A Firebase Cloud Messaging (FCM) device token stored solely to deliver real-time background alerts and cleared automatically when you sign out or delete your account.",
        ),
    ),
    LegalClause(
      number = "03",
      title = "Optional Permissions & User Controls",
      summary = "TRAOM requests permissions only for the features you choose to use, and you stay in full control at all times:",
      bullets =
        listOf(
          "Live Location (Active Trips & Route Distance): Requested only when you open the Live Crew Map or auto-detect your origin city in Budget Estimator. Sharing stops automatically when a trip is marked completed, when you leave a group, or whenever you revoke Location permission.",
          "Real-Time Notifications: Requested via Android's runtime permission prompt to deliver timely alerts for group chats, trip invites, follow requests, live crew pings, and community replies even when the app is closed. You can disable notifications anytime in Android settings.",
          "Privacy-First Photo Picker & Optional Camera: Profile photos, cover photos, trip covers, and stories use Android's built-in Photo Picker (only the photo you select is shared — TRAOM never scans your gallery).",
          "Presence, Cache & Local PDFs: Lightweight online/last-active timestamps and Firebase authentication tokens keep chats and crew presence synced. Exported Photo Itinerary PDFs are rendered locally in your app cache and shared only when you tap Share or Open PDF. You can review or revoke any permission anytime in Android device settings.",
        ),
    ),
    LegalClause(
      number = "04",
      title = "How We Use Your Information",
      summary = "Your information is processed solely to deliver, personalize, and safeguard TRAOM:",
      bullets =
        listOf(
          "Operate private trip groups, real-time messaging, shared expense splitting, active live crew maps, and timely crew notifications.",
          "Calculate route distances, live city suggestions, weather snapshots, AI travel itineraries, illustrated Photo Itinerary PDFs, and trip budget estimates.",
          "Display 24-hour Community Chat messages and Travel Stories to signed-in travelers.",
          "Protect community safety through content moderation, user reporting, user blocking, and Firebase App Check integrity verification.",
          "Provide user support via $TRAOM_SUPPORT_EMAIL and resolve technical or account requests.",
        ),
    ),
    LegalClause(
      number = "05",
      title = "Unbreachable Privacy Commitment & Controlled Sharing",
      summary = "Your personal data is protected by our unbreachable privacy commitment — TRAOM never trades, rents, or hands over your personal information to advertisers, marketers, or third-party data brokers.",
      bullets =
        listOf(
          "Within Your Trip Groups: Only verified members of an active trip you create or join can view that trip's details, group chat, shared expenses, and your active live crew map position until the trip is completed.",
          "Travel Circle & Discoverability Controls: Follow requests require approval, and you can toggle profile discoverability anytime. Your public traveler badge includes only non-sensitive display details (name, TRAOM ID, initials, avatar, online status) — never your email, phone number, UPI ID, or emergency contact.",
          "Community & Stories: Posts shared in Community Chat, Travel Stories, and public Feedback are visible to signed-in TRAOM travelers.",
          "Legal Compliance: Information may be disclosed only if required by valid law, court order, or to protect user safety and prevent fraud or harm.",
        ),
    ),
    LegalClause(
      number = "06",
      title = "Third-Party Infrastructure & Integrations",
      summary = "TRAOM uses trusted, industry-standard services solely to provide core app functionality:",
      bullets =
        listOf(
          "Google Firebase (Authentication, Cloud Firestore, Cloud Functions, Cloud Messaging, Cloud Storage, App Check, Firebase AI Logic) for secure sign-in, real-time sync, push notifications, app attestation, and AI planning.",
          "Google Identity / Android Credential Manager for secure passwordless Google Sign-In.",
          "Public mapping, geocoding, road-routing, weather, destination photo, and audio preview services (such as OpenStreetMap, OSRM, Open-Meteo, Wikimedia) for maps, route distance, and Explore guides.",
          "Installed UPI Apps (Google Pay, PhonePe, Paytm, BHIM): Launched externally via standard Android UPI intents only when you choose to pay a trip settlement.",
        ),
    ),
    LegalClause(
      number = "07",
      title = "Data Retention & 24-Hour Auto-Expiry",
      summary = "We retain data only for as long as needed to deliver the service safely:",
      bullets =
        listOf(
          "Automatic 24-Hour Expiry: Community Chat messages and Travel Stories automatically expire and are cleaned up after 24 hours.",
          "Message & Chat Deletion Controls: You can delete individual direct or group messages (Delete for Me or Delete for Everyone) and clear or delete conversations anytime. Messages deleted for everyone are removed for all participants, while Delete for Me and Clear/Delete Chat hide history cleanly for your account.",
          "Account & Saved Records: Your profile, cover photo, saved places, and budget estimates stay synced until you edit, remove, or delete your account.",
          "Safety & Abuse Records: Submitted content reports may be retained securely as needed to review violations and prevent repeat abuse.",
        ),
    ),
    LegalClause(
      number = "08",
      title = "Defense-in-Depth Security & Financial Privacy",
      summary = "We enforce layered, industry-standard security controls to safeguard your personal records:",
      bullets =
        listOf(
          "All traffic between TRAOM and cloud servers is encrypted in transit via HTTPS/TLS, and stored data is encrypted at rest on Google Cloud infrastructure.",
          "Strict zero-trust Firestore Security Rules isolate private profiles, saved itineraries, and estimates to your authenticated UID, and restrict trips to verified group members.",
          "Financial Privacy: TRAOM NEVER asks for, reads, processes, or stores your UPI PIN, OTP, bank password, CVV, or card numbers.",
          "Continuous Protection: While we maintain strict technical and organizational safeguards, no internet-connected platform can guarantee absolute immunity against every external threat; we continuously monitor and harden our infrastructure.",
        ),
    ),
    LegalClause(
      number = "09",
      title = "Children's Privacy",
      summary =
        "TRAOM is intended for travelers aged 13 and older (or the minimum age of digital consent under applicable law, including parental consent requirements under India's Digital Personal Data Protection Act). We do not knowingly collect personal data from children under 13. If you believe an underage account exists, email $TRAOM_SUPPORT_EMAIL and we will promptly delete it.",
    ),
    LegalClause(
      number = "10",
      title = "Your Privacy Rights & Permanent Account Deletion",
      summary = "You have full ownership and control over your personal data at all times:",
      bullets =
        listOf(
          "Edit or Clear Anytime: Update or remove your profile photo, cover photo, phone number, UPI ID, or emergency contact anytime from Profile → Edit Profile.",
          "Block & Safety Controls: Block or unblock any traveler anytime from Direct Chat, Community Chat, Stories, or Profile → Settings (⚙️) → Safety & Blocked Users.",
          "Instant In-App Deletion: Go to Profile → Settings (⚙️) → Delete Account & Cloud Data and type DELETE to permanently erase your profile, public badge, saved itineraries, estimates, active stories, community posts, and sign-in credentials.",
          "Email Data Requests: You may also request data deletion or privacy assistance anytime by writing to $TRAOM_SUPPORT_EMAIL.",
        ),
    ),
    LegalClause(
      number = "11",
      title = "Policy Updates",
      summary =
        "We may revise this Privacy Policy when new features are introduced or legal standards evolve. Material updates will be reflected by a new policy version and Effective Date inside the app, and new or returning users may be prompted to review updated terms.",
    ),
    LegalClause(
      number = "12",
      title = "Grievance Officer & Official Privacy Contact",
      summary =
        "For any privacy questions, data access/deletion requests, or grievance redressal under applicable data protection laws, contact TRAOM Support directly at $TRAOM_SUPPORT_EMAIL or via Profile → Settings (⚙️) → Send Feedback & Ratings. We aim to respond to all legitimate requests within 7 business days.",
    ),
  )

private val TERMS_AND_CONDITIONS_CLAUSES: List<LegalClause> =
  listOf(
    LegalClause(
      number = "01",
      title = "Acceptance of Terms & Conditions",
      summary =
        "These Terms & Conditions (\"Terms\") form a legally binding agreement between you and TRAOM governing your download, installation, access, and use of the TRAOM Android application and related cloud services. By tapping \"Agree & Continue\", signing in with Google, or using TRAOM, you accept these Terms and our Privacy Policy in full. If you do not agree, please do not use the application.",
    ),
    LegalClause(
      number = "02",
      title = "Eligibility & Account Security",
      summary = "To keep TRAOM safe, authentic, and dependable for every traveler:",
      bullets =
        listOf(
          "You must be at least 13 years old (or meet the legal age of digital consent in your country, with verifiable parental/guardian consent if required by local law).",
          "You are solely responsible for safeguarding the Google account and Android device used to access TRAOM, and for all activity conducted under your account.",
          "You agree to provide truthful profile information and never impersonate another person, travel agency, or TRAOM Team staff.",
        ),
    ),
    LegalClause(
      number = "03",
      title = "Permitted Use of TRAOM Services",
      summary =
        "TRAOM grants you a personal, limited, non-exclusive, revocable, non-transferable license to use the app for lawful personal and group travel planning, including creating trip groups, private 1-on-1 and group messaging, splitting shared trip expenses, estimating travel budgets, exploring destinations, sharing 24-hour travel stories, and unlocking Trip & Story milestone stage tags.",
    ),
    LegalClause(
      number = "04",
      title = "User-Generated Content (UGC) & Ownership License",
      summary = "You retain full ownership of all original content you create and upload to TRAOM:",
      bullets =
        listOf(
          "By uploading photos, cover images, videos, stories, itineraries, chat messages, or feedback, you grant TRAOM a limited, non-exclusive, royalty-free, worldwide license strictly to host, compress, store, sync, and display that content within the app for its intended audience.",
          "You confirm that you own or have permission to share all uploaded media and text, and that your content does not infringe any copyright, trademark, or privacy rights of third parties.",
          "This license ends when you delete the content (such as via Delete for Everyone or story removal) or permanently delete your account, subject to routine backup/safety-log retention.",
        ),
    ),
    LegalClause(
      number = "05",
      title = "Community Guidelines & Zero-Tolerance Conduct",
      summary = "TRAOM enforces strict zero tolerance for abusive or harmful behavior across Community Chat, Stories, Feedback, and Trip Groups. You strictly agree NOT to:",
      bullets =
        listOf(
          "Post hate speech, harassment, bullying, threats, profanity, defamation, sexually explicit content, graphic violence, or content promoting self-harm or illegal acts.",
          "Send spam, phishing links, fake travel bookings, scams, malware, or unauthorized commercial advertisements.",
          "Publish another individual's private personal data (phone numbers, addresses, financial details, private photos) without their explicit consent.",
          "Enforcement: Automated filters and moderation tools may immediately block or remove offending posts and impose temporary chat suspensions or permanent account bans. Every user can Report violating content or Block abusive users anytime.",
        ),
    ),
    LegalClause(
      number = "06",
      title = "Trip Groups, Admin Roles & Safety Invitations",
      summary = "Group travel coordination works best with mutual trust and transparent controls:",
      bullets =
        listOf(
          "Trip creators and promoted Group Admins may edit trip details, manage group photos, toggle admin-only messaging, invite or remove members, and mark trips as completed.",
          "Safety Invites require recipient acceptance before joining; share invite codes and links only with people you trust.",
          "Any member may leave a trip group voluntarily at any time from Trip Details.",
        ),
    ),
    LegalClause(
      number = "07",
      title = "Shared Wallet, Expense Splits & UPI Payment Disclaimer",
      summary = "Please read carefully before recording or settling group expenses:",
      bullets =
        listOf(
          "TRAOM is strictly an expense-tracking and split-calculation tool. TRAOM is NOT a bank, payment aggregator, UPI issuer, NBFC, or escrow service.",
          "TRAOM does NOT hold funds, process payments, deduct commissions, or access your bank account or UPI PIN.",
          "When you tap Pay via UPI, Android redirects you to your own installed UPI app (Google Pay, PhonePe, Paytm, BHIM, etc.). Every monetary transfer happens directly between travelers via their chosen banking/UPI provider.",
          "TRAOM is not responsible for failed, delayed, duplicate, misdirected, or disputed payments between group members.",
        ),
    ),
    LegalClause(
      number = "08",
      title = "Trip Estimates, Road Distances & AI Planner Disclaimer",
      summary = "Planning intelligence in TRAOM is designed to assist — never replace — official verification:",
      bullets =
        listOf(
          "Auto-calculated road distances, train/bus/flight/fuel fare estimates, hotel & food ranges, weather snapshots, and AI-generated itineraries are indicative estimates only.",
          "Real-world ticket availability, IRCTC/airline tariffs, toll charges, temple/monument timings, road closures, and travel permits can change without prior notice.",
          "Always verify final prices, timings, safety advisories, and reservations directly with official transport operators, hotels, and local authorities before booking or departing.",
        ),
    ),
    LegalClause(
      number = "09",
      title = "Live Location & Real-Time Notifications",
      summary =
        "Live Location sharing during active trips and Real-Time Push Notifications are user-controlled features designed to keep your trip crew coordinated safely:",
      bullets =
        listOf(
          "Active Trip Live Map: Live Location is shared only with verified members of your active trip groups when you grant Location permission, and stops automatically when a trip is marked completed, when you leave the group, or when you revoke permission.",
          "Push & In-App Alerts: When Notification permission is granted, TRAOM delivers instant alerts for group messages, trip invites, follow requests, live crew pings, and community replies even when the app is closed.",
          "User Control & Safety Disclaimer: You may enable, pause, or revoke Location and Notification permissions anytime in Android device settings. Real-world GPS accuracy and alert timing depend on device signal, network coverage, and OS battery settings. TRAOM is NOT an emergency rescue service — in any emergency, immediately contact official local services (such as 112 in India).",
        ),
    ),
    LegalClause(
      number = "10",
      title = "Intellectual Property & Platform Integrity",
      summary = "All TRAOM branding, logos, visual layouts, app architecture, and proprietary code are protected intellectual property of TRAOM. You agree NOT to:",
      bullets =
        listOf(
          "Copy, resell, redistribute, reverse-engineer, decompile, or extract source code from the application.",
          "Use automated bots, scrapers, or tampered app builds to bypass Firebase App Check, security rules, or rate limits.",
          "Interfere with, overload, or disrupt TRAOM's cloud infrastructure or another traveler's experience.",
        ),
    ),
    LegalClause(
      number = "11",
      title = "Suspension, Termination & Account Deletion",
      summary = "Both you and TRAOM have clear termination rights:",
      bullets =
        listOf(
          "Your Right to Leave: You may stop using TRAOM and permanently delete your account and cloud data anytime via Profile → Settings (⚙️) → Delete Account & Cloud Data.",
          "Our Enforcement Right: We may suspend, restrict, or permanently terminate access without prior notice if we reasonably detect a violation of these Terms, abusive UGC, fraudulent activity, or threats to user safety or system security.",
        ),
    ),
    LegalClause(
      number = "12",
      title = "Disclaimer of Warranties & Limitation of Liability",
      summary =
        "TRAOM is provided strictly on an \"AS IS\" and \"AS AVAILABLE\" basis without warranties of any kind, whether express or implied, including uninterrupted availability, complete accuracy of third-party maps/fares, or fitness for a particular travel purpose. To the fullest extent permitted by applicable law, TRAOM and its developer team shall not be liable for any indirect, incidental, consequential, travel-related, personal-injury, or financial losses arising from your use of the app, third-party services, UPI apps, or interactions with other users.",
    ),
    LegalClause(
      number = "13",
      title = "Governing Law, Updates & Official Support Contact",
      summary =
        "These Terms & Conditions are governed by and construed in accordance with the laws of India. We may update these Terms periodically to reflect new features or legal requirements; continued use of TRAOM after updates take effect constitutes acceptance of the revised Terms. For any disputes, legal notices, safety escalations, or support queries, please reach out in good faith to our official support email: $TRAOM_SUPPORT_EMAIL.",
    ),
  )

@Composable
fun FirstInstallLegalConsentScreen(
  onAccepted: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isChecked by remember { mutableStateOf(false) }
  var openLegalTab by remember { mutableStateOf<LegalDocumentTab?>(null) }

  openLegalTab?.let { tab ->
    PrivacyPolicyTermsDialog(
      onDismiss = { openLegalTab = null },
      initialTab = tab,
    )
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero Brand Logo Showcase (blends seamlessly into pure black canvas)
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .padding(top = 12.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        val consentLogoBitmap =
          rememberSampledDrawableBitmap(resId = R.drawable.traom_brand_logo, targetMaxDimPx = 640)
        Box(
          modifier =
            Modifier.size(180.dp)
              .clip(RoundedCornerShape(28.dp))
              .border(1.dp, TraomLiquidSpecularBright, RoundedCornerShape(28.dp))
              .testTag("onboarding_brand_logo"),
          contentAlignment = Alignment.Center,
        ) {
            if (consentLogoBitmap != null) {
              Image(
                bitmap = consentLogoBitmap,
                contentDescription = "TRAOM — Travel Beyond Boundaries",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

        Box(
          modifier =
            Modifier.width(56.dp)
              .height(2.dp)
              .clip(CircleShape)
              .background(
                Brush.horizontalGradient(
                  colors = listOf(Color.Transparent, TraomGold, Color.Transparent),
                ),
              ),
        )

        Text(
          text = "Explore destinations, plan group trips & travel smarter with your crew.",
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
          color = TraomTextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 12.dp),
        )
      }

      // Clean Minimal Policy & Consent Deck
      Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Unified Policies Card (Privacy Policy + Terms & Conditions)
        Surface(
          color = TraomLiquidGlassTop,
          shape = RoundedCornerShape(22.dp),
          border = BorderStroke(1.dp, TraomLiquidSpecularMuted),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            LegalOnboardingDocRow(
              icon = Icons.Filled.Policy,
              title = "Privacy Policy",
              subtitle = "How your data stays safe & private",
              testTag = "onboarding_read_privacy_policy",
              onClick = { openLegalTab = LegalDocumentTab.PRIVACY },
            )
            HorizontalDivider(
              color = TraomLiquidSpecularMuted,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            LegalOnboardingDocRow(
              icon = Icons.Filled.Description,
              title = "Terms & Conditions",
              subtitle = "Guidelines for using TRAOM",
              testTag = "onboarding_read_terms",
              onClick = { openLegalTab = LegalDocumentTab.TERMS },
            )
          }
        }

        // Sleek Consent Checkbox Card
        Surface(
          onClick = { isChecked = !isChecked },
          color = if (isChecked) TraomGoldSoft.copy(alpha = 0.35f) else TraomLiquidPillFill,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, if (isChecked) TraomGold else TraomLiquidSpecularMuted),
          modifier = Modifier.fillMaxWidth().testTag("onboarding_legal_checkbox_row"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Checkbox(
              checked = isChecked,
              onCheckedChange = { isChecked = it },
              colors =
                CheckboxDefaults.colors(
                  checkedColor = TraomGold,
                  uncheckedColor = TraomTextSecondary,
                  checkmarkColor = TraomOnGold,
                ),
              modifier = Modifier.testTag("onboarding_legal_checkbox"),
            )
            Text(
              text =
                buildAnnotatedString {
                  append("I agree to the ")
                  withStyle(SpanStyle(color = TraomGold, fontWeight = FontWeight.SemiBold)) {
                    append("Privacy Policy")
                  }
                  append(" & ")
                  withStyle(SpanStyle(color = TraomGold, fontWeight = FontWeight.SemiBold)) {
                    append("Terms & Conditions")
                  }
                },
              style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
              color = TraomTextPrimary,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Primary CTA Button
        Button(
          onClick = onAccepted,
          enabled = isChecked,
          shape = RoundedCornerShape(18.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = TraomGold,
              contentColor = TraomOnGold,
              disabledContainerColor = TraomDisabledFill,
              disabledContentColor = TraomDisabledText,
            ),
          modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("onboarding_legal_agree_button"),
        ) {
          Text(
            text = "Agree & Continue",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LegalOnboardingDocRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier.size(38.dp)
          .clip(CircleShape)
          .background(TraomGoldSoft)
          .border(1.dp, TraomGold.copy(alpha = 0.45f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = TraomGold,
        modifier = Modifier.size(19.dp),
      )
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = TraomTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = "Open $title",
      tint = TraomGold.copy(alpha = 0.9f),
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
fun PrivacyPolicyTermsDialog(
  onDismiss: () -> Unit,
  initialTab: LegalDocumentTab = LegalDocumentTab.PRIVACY,
) {
  val context = LocalContext.current
  var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
  val scrollState = rememberScrollState()

  LaunchedEffect(selectedTab) {
    scrollState.scrollTo(0)
  }

  val activeClauses =
    if (selectedTab == LegalDocumentTab.PRIVACY) PRIVACY_POLICY_CLAUSES
    else TERMS_AND_CONDITIONS_CLAUSES

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.traomDialogModifier().fillMaxHeight(0.88f),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(TraomGoldSoft),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (selectedTab == LegalDocumentTab.PRIVACY) Icons.Filled.Policy
                  else Icons.Filled.Description,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "TRAOM Legal Center",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "Effective Dec 2026 • Policy v$LEGAL_POLICY_VERSION • App V${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("privacy_policy_close"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close legal document", tint = TraomTextSecondary)
          }
        }

        // Segmented 2-Tab Bar: Privacy Policy | Terms & Conditions
        Surface(
          color = TraomSurfaceElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, TraomBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            LegalTabButton(
              label = "Privacy Policy",
              icon = Icons.Filled.Policy,
              selected = selectedTab == LegalDocumentTab.PRIVACY,
              testTag = "legal_tab_privacy",
              onClick = { selectedTab = LegalDocumentTab.PRIVACY },
              modifier = Modifier.weight(1f),
            )
            LegalTabButton(
              label = "Terms & Cond.",
              icon = Icons.Filled.Description,
              selected = selectedTab == LegalDocumentTab.TERMS,
              testTag = "legal_tab_terms",
              onClick = { selectedTab = LegalDocumentTab.TERMS },
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Scrollable Document Body
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .verticalScroll(scrollState),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Trust Highlights Banner
          Surface(
            color = TraomGoldSoft.copy(alpha = 0.6f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  if (selectedTab == LegalDocumentTab.PRIVACY) "Data Safety At a Glance"
                  else "Terms & Conditions Summary",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
              if (selectedTab == LegalDocumentTab.PRIVACY) {
                TrustHighlightRow(
                  icon = Icons.Filled.Lock,
                  text = "Encrypted in transit (HTTPS/TLS) & protected with zero-trust Firebase Rules",
                )
                TrustHighlightRow(
                  icon = Icons.Filled.VerifiedUser,
                  text = "Unbreachable privacy commitment • Private Android Photo Picker (no gallery scanning)",
                )
                TrustHighlightRow(
                  icon = Icons.Filled.GppGood,
                  text = "24h auto-expiry on public posts/stories • Delete messages, chats, or account anytime in Settings",
                )
              } else {
                TrustHighlightRow(
                  icon = Icons.Filled.GppGood,
                  text = "Strict safety standards against abuse & spam — Report & Block built in",
                )
                TrustHighlightRow(
                  icon = Icons.Filled.Lock,
                  text = "UPI payments run in your own UPI app — TRAOM never holds funds or PINs",
                )
                TrustHighlightRow(
                  icon = Icons.Filled.VerifiedUser,
                  text = "User-controlled Live Location & Notifications for smooth active trip crew updates",
                )
              }
            }
          }

          // Numbered Clauses
          activeClauses.forEach { clause ->
            LegalClauseCard(clause = clause)
          }

          // Official Support Contact Card (support@traom.in)
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("legal_support_contact_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Email,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Official Support & Grievance Contact",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TraomGold,
                )
              }
              Text(
                text = "Have questions about your privacy, Terms & Conditions, safety reports, or account deletion? Reach TRAOM Support directly:",
                style = MaterialTheme.typography.bodySmall,
                color = TraomTextSecondary,
              )
              Text(
                text = TRAOM_SUPPORT_EMAIL,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { openTraomSupportEmail(context) },
                  colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("legal_email_support_button"),
                ) {
                  Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Email Support",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                OutlinedButton(
                  onClick = { copyTraomSupportEmail(context) },
                  border = BorderStroke(1.dp, TraomBorder),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("legal_copy_email_button"),
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TraomGold, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Copy Email",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        HorizontalDivider(color = TraomBorder)

        // Footer Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              selectedTab =
                if (selectedTab == LegalDocumentTab.PRIVACY) LegalDocumentTab.TERMS
                else LegalDocumentTab.PRIVACY
            },
            border = BorderStroke(1.dp, TraomBorder),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("legal_switch_tab_button"),
          ) {
            Text(
              text = if (selectedTab == LegalDocumentTab.PRIVACY) "Read Terms" else "Read Privacy",
              color = TraomTextPrimary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("privacy_policy_accept_button"),
          ) {
            Text(
              text = "I Understand",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegalTabButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) TraomGold else TraomSurfaceElevated,
    shape = RoundedCornerShape(10.dp),
    modifier = modifier.heightIn(min = 42.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) TraomOnGold else TraomTextSecondary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) TraomOnGold else TraomTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun TrustHighlightRow(
  icon: ImageVector,
  text: String,
) {
  Row(
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = TraomSuccess,
      modifier = Modifier.padding(top = 1.dp).size(15.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = TraomTextPrimary,
    )
  }
}

@Composable
private fun LegalClauseCard(
  clause: LegalClause,
) {
  Surface(
    color = TraomSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(0.8.dp, TraomBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.5f)),
        ) {
          Text(
            text = clause.number,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TraomGold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
        Text(
          text = clause.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = TraomTextPrimary,
        )
      }
      Text(
        text = clause.summary,
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
        color = TraomTextPrimary.copy(alpha = 0.9f),
      )
      if (clause.bullets.isNotEmpty()) {
        Column(
          modifier = Modifier.padding(top = 2.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          clause.bullets.forEach { bullet ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(7.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Text(
                text = "•",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
              Text(
                text = bullet,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = TraomTextSecondary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AboutTraomDialog(
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()

  Dialog(
    onDismissRequest = onDismiss,
    properties = TraomDialogProperties,
  ) {
    Surface(
      color = TraomSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.traomDialogModifier().fillMaxHeight(0.84f),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header with TRAOM emblem, title, version pill & close button
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            val aboutLogoBitmap =
              rememberSampledDrawableBitmap(
                resId = com.example.R.drawable.traom_brand_logo,
                targetMaxDimPx = 192,
              )
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.Black)
                  .border(1.dp, TraomGold.copy(alpha = 0.72f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              if (aboutLogoBitmap != null) {
                Image(
                  bitmap = aboutLogoBitmap,
                  contentDescription = "TRAOM Logo",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize().padding(2.dp),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.Explore,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "About TRAOM",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomTextPrimary,
                )
                Surface(
                  color = TraomGoldSoft,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(0.8.dp, TraomGold.copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = "V${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = "Travel Beyond Boundaries",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("about_traom_close"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close About TRAOM",
              tint = TraomTextSecondary,
            )
          }
        }

        HorizontalDivider(color = TraomBorder)

        // Scrollable Body
        Column(
          modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(scrollState),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Brand Story & Mission Note Card
          Surface(
            color = TraomGoldSoft.copy(alpha = 0.55f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Plan Together. Travel Safer. Split Smarter.",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomGold,
              )
              Text(
                text =
                  "The best journeys aren't just about the destinations — they're about the people traveling beside you. TRAOM was crafted so travel crews can stop juggling scattered chats, messy expense spreadsheets, and endless \"where are you?\" calls.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = TraomTextPrimary,
              )
              Text(
                text =
                  "Whether you're chasing mountain sunrises, road-tripping across highways, or exploring hidden trails, TRAOM unites private 1-on-1 and group chats, live crew maps, 1-day-per-page Photo Itinerary PDFs, instant route budget estimation & UPI expense splits, 24-hour travel stories, and Trip & Story milestone tags inside one calm obsidian-glass experience.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = TraomTextPrimary.copy(alpha = 0.9f),
              )
            }
          }

          // 4-Point Crew Highlights Card
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
              Text(
                text = "BUILT FOR REAL TRAVEL CREWS",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                ),
                color = TraomGold,
              )
              TrustHighlightRow(
                icon = Icons.Filled.VerifiedUser,
                text = "Invite-only trip groups with private chat, live crew maps, and fair UPI expense splitting.",
              )
              TrustHighlightRow(
                icon = Icons.Filled.GppGood,
                text = "Full messaging control — seen receipts, Delete for Me / Everyone, and Clear or Delete Chat anytime.",
              )
              TrustHighlightRow(
                icon = Icons.Filled.Lock,
                text = "Privacy-first & ad-free — unbreachable privacy commitment, 24h stories, and instant Settings controls.",
              )
              TrustHighlightRow(
                icon = Icons.Filled.Favorite,
                text = "Unlock Trip & Story stage tags as you travel — crafted with care by the TRAOM Team.",
              )
            }
          }

          // Official Support & Contact Card (Email lives cleanly inside About TRAOM)
          Surface(
            color = TraomSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, TraomBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(36.dp)
                      .clip(CircleShape)
                      .background(TraomGoldSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Email,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Need Help or Have Feedback?",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TraomTextPrimary,
                  )
                  Text(
                    text = TRAOM_SUPPORT_EMAIL,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomGold,
                  )
                }
              }
              Text(
                text =
                  "Questions, trip feature ideas, or feedback — write to our support team anytime and we'll get back to you promptly.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = TraomTextSecondary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    openTraomSupportEmail(context, subject = "TRAOM App Support & Feedback")
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = TraomGold,
                    contentColor = TraomOnGold,
                  ),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("about_traom_email_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Email,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Email Support",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                  )
                }
                OutlinedButton(
                  onClick = { copyTraomSupportEmail(context) },
                  border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("about_traom_copy_email_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = TraomGold,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Copy Email",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TraomTextPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }

        HorizontalDivider(color = TraomBorder)

        // Footer Control
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(
            containerColor = TraomGold,
            contentColor = TraomOnGold,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("about_traom_done_button"),
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

