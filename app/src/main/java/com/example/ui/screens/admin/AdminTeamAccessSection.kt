package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminRole
import com.example.data.model.AdminTeamMember
import com.example.ui.components.TraomLiquidGlassPanel
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomLiquidPillFill
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.example.ui.theme.TraomWarning
import java.util.Locale

private val TeamEmerald = Color(0xFF22C55E)
private val TeamCrimson = Color(0xFFEF4444)
private val TeamSky = Color(0xFF38BDF8)

@Composable
fun AdminTeamAccessCard(
  teamMembers: List<AdminTeamMember>,
  isSavingTeam: Boolean,
  onAddOrUpdateMember: (
    email: String,
    displayName: String,
    role: AdminRole,
    note: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onChangeMemberRole: (AdminTeamMember, AdminRole) -> Unit,
  onToggleMemberActive: (AdminTeamMember) -> Unit,
  onRemoveMember: (AdminTeamMember) -> Unit,
) {
  var emailInput by rememberSaveable { mutableStateOf("") }
  var nameInput by rememberSaveable { mutableStateOf("") }
  var noteInput by rememberSaveable { mutableStateOf("") }
  var selectedRoleCode by rememberSaveable { mutableStateOf(AdminRole.MODERATOR.code) }
  var memberPendingDelete by remember { mutableStateOf<AdminTeamMember?>(null) }

  val selectedRole = remember(selectedRoleCode) { AdminRole.fromCode(selectedRoleCode) }
  val activeCount = remember(teamMembers) { teamMembers.count { it.active } }

  TraomLiquidGlassPanel(
    modifier = Modifier.fillMaxWidth().testTag("admin_team_access_card"),
    highlightGoldRim = true,
    contentPadding = PaddingValues(18.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = "Team & Co-Admin Access",
          tint = TraomGold,
          modifier = Modifier.size(22.dp),
        )
        Column {
          Text(
            text = "Team & Co-Admin Access",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
          )
          Text(
            text = "Super Owner Only • $activeCount active of ${teamMembers.size} team members",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = TraomGoldSoft,
        border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.55f)),
      ) {
        Text(
          text = "SUPER OWNER",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
          color = TraomGold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Role Guide Strip
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(TraomSurfaceElevated.copy(alpha = 0.58f))
          .border(1.dp, TraomBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
          .padding(11.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      RoleGuideLine("CO-ADMIN", "Traffic, Data Policy, Safety, Feature Flags & Releases", TraomGold)
      RoleGuideLine("MODERATOR", "Live Traffic, Safety Reports, Content Removal & Review Replies", TeamSky)
      RoleGuideLine("ANALYST", "Read-Only Live Traffic, Storage Radar, Funnel & Exports", TeamEmerald)
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Add Team Member Form
    OutlinedTextField(
      value = emailInput,
      onValueChange = { emailInput = it.take(120) },
      label = { Text("Team Member Gmail Address") },
      placeholder = { Text("teammate@gmail.com", color = TraomTextSecondary) },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      colors = adminTextFieldColors(),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("admin_team_email_input"),
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = nameInput,
        onValueChange = { nameInput = it.take(80) },
        label = { Text("Name") },
        placeholder = { Text("e.g., Rohan", color = TraomTextSecondary) },
        singleLine = true,
        colors = adminTextFieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).testTag("admin_team_name_input"),
      )
      OutlinedTextField(
        value = noteInput,
        onValueChange = { noteInput = it.take(120) },
        label = { Text("Note (Optional)") },
        placeholder = { Text("Night shift mod", color = TraomTextSecondary) },
        singleLine = true,
        colors = adminTextFieldColors(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).testTag("admin_team_note_input"),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = "ASSIGN ROLE",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
      color = TraomGold,
    )
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AdminRole.assignableTeamRoles.forEach { roleOption ->
        val selected = selectedRole == roleOption
        val roleAccent = roleAccentColor(roleOption)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) roleAccent else TraomLiquidPillFill,
          border = BorderStroke(1.dp, if (selected) roleAccent else TraomBorder),
          modifier =
            Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { selectedRoleCode = roleOption.code }
              .testTag("admin_role_select_${roleOption.code.lowercase(Locale.US)}"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
              text = roleOption.displayName,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (selected) TraomOnGold else TraomTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = selectedRole.description,
      style = MaterialTheme.typography.labelSmall,
      color = TraomTextSecondary,
    )

    Spacer(modifier = Modifier.height(12.dp))

    Button(
      onClick = {
        onAddOrUpdateMember(emailInput, nameInput, selectedRole, noteInput) {
          emailInput = ""
          nameInput = ""
          noteInput = ""
        }
      },
      enabled = !isSavingTeam && emailInput.trim().contains("@"),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_grant_team_access_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
    ) {
      if (isSavingTeam) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          color = TraomOnGold,
          strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Granting Access...", fontWeight = FontWeight.Bold)
      } else {
        Icon(imageVector = Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Grant ${selectedRole.displayName} Access", fontWeight = FontWeight.Bold)
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Live Team Roster
    Text(
      text = "TEAM ROSTER (${teamMembers.size})",
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
      color = TraomGold,
    )
    Spacer(modifier = Modifier.height(8.dp))

    if (teamMembers.isEmpty()) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TraomSurfaceElevated.copy(alpha = 0.55f))
            .padding(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No team members added yet. Add a Gmail above — their Command Center unlocks automatically on sign-in.",
          style = MaterialTheme.typography.bodySmall,
          color = TraomTextSecondary,
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        teamMembers.forEach { member ->
          TeamMemberRowCard(
            member = member,
            onChangeRole = { newRole -> onChangeMemberRole(member, newRole) },
            onToggleActive = { onToggleMemberActive(member) },
            onRequestDelete = { memberPendingDelete = member },
          )
        }
      }
    }
  }

  val pending = memberPendingDelete
  if (pending != null) {
    AlertDialog(
      onDismissRequest = { memberPendingDelete = null },
      containerColor = TraomSurfaceElevated,
      titleContentColor = TraomTextPrimary,
      textContentColor = TraomTextSecondary,
      title = {
        Text(
          text = "Remove Team Access?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = "${pending.displayName.ifBlank { pending.email }} (${pending.email}) will immediately lose access to TRAOM Command Center.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveMember(pending)
            memberPendingDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = TeamCrimson, contentColor = Color.White),
        ) {
          Text("Remove", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { memberPendingDelete = null }) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }
}

@Composable
private fun RoleGuideLine(
  badge: String,
  summary: String,
  accent: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(6.dp),
      color = accent.copy(alpha = 0.16f),
      border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
      Text(
        text = badge,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
        color = accent,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      )
    }
    Text(
      text = summary,
      style = MaterialTheme.typography.labelSmall,
      color = TraomTextSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun TeamMemberRowCard(
  member: AdminTeamMember,
  onChangeRole: (AdminRole) -> Unit,
  onToggleActive: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val role = member.parsedRole
  val accent = if (member.active) roleAccentColor(role) else TraomWarning
  val initials =
    member.displayName
      .trim()
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercase() }
      .ifBlank { member.email.take(2).uppercase(Locale.US) }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(TraomSurfaceElevated.copy(alpha = 0.72f))
        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initials,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
          color = accent,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = member.displayName.ifBlank { member.email.substringBefore("@") },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = TraomTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = if (member.active) "Active" else "Paused",
            tint = if (member.active) TeamEmerald else TraomWarning,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = member.email,
          style = MaterialTheme.typography.labelSmall,
          color = TraomTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (member.note.isNotBlank()) {
          Text(
            text = member.note,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = accent.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Switch(
        checked = member.active,
        onCheckedChange = { onToggleActive() },
        colors =
          SwitchDefaults.colors(
            checkedThumbColor = TraomOnGold,
            checkedTrackColor = TeamEmerald,
            uncheckedThumbColor = TraomTextSecondary,
            uncheckedTrackColor = TraomSurfaceElevated,
          ),
        modifier = Modifier.testTag("admin_team_toggle_${member.email}"),
      )
      IconButton(
        onClick = onRequestDelete,
        modifier = Modifier.size(40.dp).testTag("admin_team_remove_${member.email}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Remove ${member.displayName}",
          tint = TeamCrimson,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Inline Role Switcher Pills
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AdminRole.assignableTeamRoles.forEach { roleOption ->
        val isCurrent = role == roleOption
        val pillAccent = roleAccentColor(roleOption)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isCurrent) pillAccent.copy(alpha = 0.22f) else TraomLiquidPillFill,
          border = BorderStroke(1.dp, if (isCurrent) pillAccent else TraomBorder),
          modifier =
            Modifier
              .weight(1f)
              .height(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = !isCurrent) { onChangeRole(roleOption) },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = roleOption.displayName,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
              color = if (isCurrent) pillAccent else TraomTextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }

    Text(
      text =
        if (member.active) {
          "Active • ${role.displayName} access live"
        } else {
          "Paused • Access blocked until resumed"
        },
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
      color = if (member.active) TeamEmerald else TraomWarning,
    )
  }
}

fun roleAccentColor(role: AdminRole): Color =
  when (role) {
    AdminRole.OWNER -> TraomGold
    AdminRole.CO_ADMIN -> TraomGold
    AdminRole.MODERATOR -> TeamSky
    AdminRole.ANALYST -> TeamEmerald
    AdminRole.NONE -> TraomTextSecondary
  }
