package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HunterProfileEntity
import com.example.data.local.RivalEntity
import com.example.data.quest.CompetitionMetric
import com.example.data.quest.CompetitionTimeframe
import com.example.data.quest.LeaderEmoteOption
import com.example.data.quest.QuestGenerator
import com.example.data.remote.CloudCompetition
import com.example.data.remote.CloudFriendRequest
import com.example.data.remote.CloudHunterGroup
import com.example.data.remote.CloudSocialMessage
import com.example.data.remote.CompetitionWithStandings
import com.example.data.remote.GroupWithMembers
import com.example.ui.components.AddFriendDialog
import com.example.ui.components.AnimeHunterAvatar
import com.example.ui.components.CreateCompetitionDialog
import com.example.ui.components.CreateGroupDialog
import com.example.ui.components.EditRivalStatsDialog
import com.example.ui.components.JoinByCodeDialog
import com.example.ui.components.RankBadge
import com.example.ui.components.SocialChatDialog
import com.example.ui.components.SystemCard
import com.example.ui.components.resolveAuraColor
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.SoloFitUiState
import kotlinx.coroutines.flow.Flow
import java.text.NumberFormat
import java.util.Locale

private data class LeaderboardRow(
    val id: Long,
    val name: String,
    val tag: String,
    val level: Int,
    val rank: String,
    val weeklyXp: Int,
    val weeklySteps: Int,
    val streakDays: Int,
    val weeklyWorkouts: Int,
    val characterClass: String,
    val bodyType: String,
    val headgearKey: String,
    val auraKey: String,
    val hairStyle: String,
    val hairColorKey: String,
    val skinToneKey: String,
    val weaponKey: String,
    val isSelf: Boolean,
    val rivalEntity: RivalEntity? = null
)

@Composable
fun RivalsScreen(
    uiState: SoloFitUiState,
    currentUserId: String,
    incomingRequests: List<CloudFriendRequest>,
    groupsWithMembers: List<GroupWithMembers>,
    competitionsWithStandings: List<CompetitionWithStandings>,
    observeDuelMessages: (String) -> Flow<List<CloudSocialMessage>>,
    observeGroupMessages: (String) -> Flow<List<CloudSocialMessage>>,
    onSendDuelMessage: (recipientUid: String, text: String, type: String) -> Unit,
    onSendLeaderEmote: (recipientUid: String, recipientName: String, emote: LeaderEmoteOption) -> Unit,
    onSendGroupMessage: (group: CloudHunterGroup, text: String, type: String) -> Unit,
    onCopyTextFeedback: (String) -> Unit,
    onAddRivalFromCode: (code: String, tag: String, pin: Boolean) -> Unit,
    onAddManualRival: (
        name: String,
        tag: String,
        level: Int,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int,
        pin: Boolean,
        characterClass: String,
        auraKey: String
    ) -> Unit,
    onUpdateRivalStats: (
        rival: RivalEntity,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int
    ) -> Unit,
    onPinRival: (Long) -> Unit,
    onDeleteRival: (Long) -> Unit,
    onRefreshLiveRivals: () -> Unit,
    onAcceptFriendRequest: (CloudFriendRequest) -> Unit,
    onDeclineFriendRequest: (CloudFriendRequest) -> Unit,
    onCreateGroup: (name: String, description: String, invitedFriendUids: List<String>) -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onLeaveGroup: (CloudHunterGroup) -> Unit,
    onCreateCompetition: (
        title: String,
        metric: CompetitionMetric,
        timeframe: CompetitionTimeframe,
        targetValue: Long,
        groupId: String,
        groupName: String,
        invitedMemberUids: List<String>
    ) -> Unit,
    onJoinCompetitionByCode: (String) -> Unit,
    onCompleteOrLeaveCompetition: (CloudCompetition) -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var editingRival by remember { mutableStateOf<RivalEntity?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showJoinGroupDialog by remember { mutableStateOf(false) }
    var showCreateCompetitionDialog by remember { mutableStateOf(false) }
    var preselectedGroupForComp by remember { mutableStateOf<CloudHunterGroup?>(null) }
    var showJoinCompetitionDialog by remember { mutableStateOf(false) }
    var chattingRival by remember { mutableStateOf<RivalEntity?>(null) }
    var chattingGroup by remember { mutableStateOf<CloudHunterGroup?>(null) }

    val profile = uiState.profile
    val myRank = QuestGenerator.rankForLevel(profile.level)
    val pinnedRival = uiState.rivals.firstOrNull { it.isPinned } ?: uiState.rivals.firstOrNull()
    val groupsList = remember(groupsWithMembers) { groupsWithMembers.map { it.group } }

    val leaderboard = remember(profile, uiState.weekWorkouts, uiState.rivals) {
        val selfRow = LeaderboardRow(
            id = -1L,
            name = "${profile.hunterName} (You)",
            tag = profile.equippedTitle,
            level = profile.level,
            rank = myRank,
            weeklyXp = profile.weeklyXp,
            weeklySteps = maxOf(profile.weeklySteps, profile.todaySteps),
            streakDays = profile.streakDays,
            weeklyWorkouts = uiState.weekWorkouts.size,
            characterClass = profile.characterClass,
            bodyType = profile.bodyType,
            headgearKey = profile.headgearKey,
            auraKey = profile.auraKey,
            hairStyle = profile.hairStyle,
            hairColorKey = profile.hairColorKey,
            skinToneKey = profile.skinToneKey,
            weaponKey = profile.weaponKey,
            isSelf = true
        )
        val rivalRows = uiState.rivals.map { rival ->
            LeaderboardRow(
                id = rival.id,
                name = rival.name,
                tag = rival.relationshipTag,
                level = rival.level,
                rank = rival.rank,
                weeklyXp = rival.weeklyXp,
                weeklySteps = maxOf(rival.weeklySteps, rival.todaySteps),
                streakDays = rival.streakDays,
                weeklyWorkouts = rival.weeklyWorkouts,
                characterClass = rival.characterClass,
                bodyType = rival.bodyType,
                headgearKey = rival.headgearKey,
                auraKey = rival.auraKey,
                hairStyle = rival.hairStyle,
                hairColorKey = rival.hairColorKey,
                skinToneKey = rival.skinToneKey,
                weaponKey = rival.weaponKey,
                isSelf = false,
                rivalEntity = rival
            )
        }
        (listOf(selfRow) + rivalRows).sortedByDescending { it.weeklyXp }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Arena Sub-Navigation Tabs (Clean — Friend Code moved to Settings!)
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SlateSurface,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("tab_friends"),
                        text = {
                            val badge = if (incomingRequests.isNotEmpty()) " (${incomingRequests.size})" else ""
                            Text("Friends$badge", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("tab_competitions"),
                        text = {
                            Text("Challenges (${competitionsWithStandings.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("tab_groups"),
                        text = {
                            Text("Groups (${groupsWithMembers.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (incomingRequests.isNotEmpty()) {
                        item {
                            Text(
                                text = "INCOMING FRIEND INVITES (${incomingRequests.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = soloColors.emerald
                            )
                        }
                        items(incomingRequests, key = { "req_${it.id}" }) { req ->
                            FriendRequestCard(
                                request = req,
                                onAccept = { onAcceptFriendRequest(req) },
                                onDecline = { onDeclineFriendRequest(req) }
                            )
                        }
                    }

                    if (pinnedRival != null) {
                        item {
                            HeadToHeadDuelCard(
                                profile = profile,
                                myWorkouts = uiState.weekWorkouts.size,
                                rival = pinnedRival,
                                numberFmt = numberFmt,
                                onOpenChat = {
                                    if (pinnedRival.rivalUid.isNotBlank()) {
                                        chattingRival = pinnedRival
                                    } else {
                                        onCopyTextFeedback("Add this friend via SF- code in Settings to unlock live chat & emote alerts!")
                                    }
                                },
                                onSendEmote = { emote ->
                                    if (pinnedRival.rivalUid.isNotBlank()) {
                                        onSendLeaderEmote(pinnedRival.rivalUid, pinnedRival.name, emote)
                                    } else {
                                        onCopyTextFeedback("Link ${pinnedRival.name}'s SoloFit Friend Code to send live emote alerts!")
                                    }
                                }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Leaderboard,
                                    contentDescription = "Leaderboard",
                                    tint = soloColors.gold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "FRIENDS LEADERBOARD",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            if (uiState.rivals.any { it.rivalUid.isNotBlank() }) {
                                OutlinedButton(
                                    onClick = onRefreshLiveRivals,
                                    modifier = Modifier.testTag("refresh_live_rivals_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (uiState.rivals.isEmpty()) {
                        item {
                            SystemCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GroupAdd,
                                        contentDescription = "Add Friend",
                                        tint = soloColors.violet,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "NO FRIENDS ADDED YET",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap Add Friend to enter your friend's short SF- code (view yours anytime in Settings). Talk trash, hype each other up, and flex Leader Emotes!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { showAddFriendDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = soloColors.violet,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("empty_add_friend_button")
                                    ) {
                                        Text("Add Friend", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(leaderboard, key = { idx, row -> "${row.isSelf}_${row.id}_$idx" }) { index, row ->
                        LeaderboardRowCard(
                            position = index + 1,
                            row = row,
                            numberFmt = numberFmt,
                            onChat = {
                                row.rivalEntity?.let { rival ->
                                    if (rival.rivalUid.isNotBlank()) {
                                        chattingRival = rival
                                    } else {
                                        onCopyTextFeedback("Add via Friend Code to chat live with ${rival.name}!")
                                    }
                                }
                            },
                            onPin = { row.rivalEntity?.let { onPinRival(it.id) } },
                            onEdit = { row.rivalEntity?.let { editingRival = it } },
                            onDelete = { row.rivalEntity?.let { onDeleteRival(it.id) } }
                        )
                    }
                }

                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    preselectedGroupForComp = null
                                    showCreateCompetitionDialog = true
                                },
                                modifier = Modifier.weight(1f).testTag("new_competition_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.gold,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Challenge", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { showJoinCompetitionDialog = true },
                                modifier = Modifier.testTag("join_competition_code_button")
                            ) {
                                Text("Join Code", style = MaterialTheme.typography.labelLarge)
                            }
                            IconButton(onClick = onRefreshLiveRivals) {
                                Icon(Icons.Default.Refresh, contentDescription = "Sync competition standings", tint = soloColors.cyan)
                            }
                        }
                    }

                    if (competitionsWithStandings.isEmpty()) {
                        item {
                            SystemCard(glowColor = soloColors.gold) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsRun,
                                        contentDescription = "Workout Competitions",
                                        tint = soloColors.gold,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "START A WORKOUT COMPETITION",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Launch a challenge like Weekly Most Steps (whoever gets the most steps wins!), Most XP, Most Workouts, or Longest Streak — solo with friends or for a whole group.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = {
                                            preselectedGroupForComp = null
                                            showCreateCompetitionDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = soloColors.gold,
                                            contentColor = ObsidianBg
                                        )
                                    ) {
                                        Text("Create Weekly Steps Challenge", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    } else {
                        items(competitionsWithStandings, key = { "comp_${it.competition.id}" }) { item ->
                            CompetitionCard(
                                data = item,
                                currentUserId = currentUserId,
                                numberFmt = numberFmt,
                                onCopyInvite = { code ->
                                    clipboard.setText(AnnotatedString(code))
                                    onCopyTextFeedback("Challenge code $code copied! Share it with friends.")
                                },
                                onShareInvite = { comp ->
                                    val metric = CompetitionMetric.fromKey(comp.metricType)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my SoloFit challenge \"${comp.title}\" (${metric.label})! Enter Challenge Code: ${comp.inviteCode}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Challenge Code"))
                                },
                                onCompleteOrLeave = { onCompleteOrLeaveCompetition(item.competition) }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showCreateGroupDialog = true },
                                modifier = Modifier.weight(1f).testTag("new_group_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = soloColors.cyan,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Group", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { showJoinGroupDialog = true },
                                modifier = Modifier.testTag("join_group_code_button")
                            ) {
                                Text("Join Code", style = MaterialTheme.typography.labelLarge)
                            }
                            IconButton(onClick = onRefreshLiveRivals) {
                                Icon(Icons.Default.Refresh, contentDescription = "Sync group members", tint = soloColors.cyan)
                            }
                        }
                    }

                    if (groupsWithMembers.isEmpty()) {
                        item {
                            SystemCard(glowColor = soloColors.violet) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = "Create Group",
                                        tint = soloColors.cyan,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "NO GROUPS YET",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Create a training squad for friends, family, or coworkers, chat & share emotes together, and launch Group Challenges!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { showCreateGroupDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = soloColors.cyan,
                                            contentColor = ObsidianBg
                                        )
                                    ) {
                                        Text("Create Your First Group", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    } else {
                        items(groupsWithMembers, key = { "grp_${it.group.id}" }) { groupItem ->
                            GroupCard(
                                data = groupItem,
                                currentUserId = currentUserId,
                                numberFmt = numberFmt,
                                onCopyInvite = { code ->
                                    clipboard.setText(AnnotatedString(code))
                                    onCopyTextFeedback("Group code $code copied! Share it so others can join.")
                                },
                                onShareInvite = { grp ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my SoloFit group \"${grp.name}\"! Enter Group Code: ${grp.inviteCode}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Group Code"))
                                },
                                onOpenSquadChat = { chattingGroup = groupItem.group },
                                onCreateGroupChallenge = {
                                    preselectedGroupForComp = groupItem.group
                                    showCreateCompetitionDialog = true
                                },
                                onLeaveGroup = { onLeaveGroup(groupItem.group) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                when (selectedTab) {
                    0 -> showAddFriendDialog = true
                    1 -> {
                        preselectedGroupForComp = null
                        showCreateCompetitionDialog = true
                    }
                    else -> showCreateGroupDialog = true
                }
            },
            containerColor = when (selectedTab) {
                0 -> soloColors.violet
                1 -> soloColors.gold
                else -> soloColors.cyan
            },
            contentColor = if (selectedTab == 0) Color.White else ObsidianBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_rival_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (selectedTab) {
                        0 -> Icons.Default.GroupAdd
                        1 -> Icons.Default.EmojiEvents
                        else -> Icons.Default.Add
                    },
                    contentDescription = when (selectedTab) {
                        0 -> "Add Friend"
                        1 -> "New Challenge"
                        else -> "Create Group"
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (selectedTab) {
                        0 -> "Add Friend"
                        1 -> "New Challenge"
                        else -> "New Group"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    chattingRival?.let { target ->
        val msgs by remember(target.rivalUid) { observeDuelMessages(target.rivalUid) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val isLeading = profile.weeklyXp >= target.weeklyXp
        SocialChatDialog(
            title = "DUEL CHAT • ${target.name}",
            subtitle = if (isLeading) "You lead by +${profile.weeklyXp - target.weeklyXp} XP" else "${target.name} leads by +${target.weeklyXp - profile.weeklyXp} XP",
            currentUserId = currentUserId,
            messages = msgs,
            isLeading = isLeading,
            showEmotes = true,
            onSendMessage = { txt, msgType -> onSendDuelMessage(target.rivalUid, txt, msgType) },
            onSendEmote = { emote -> onSendLeaderEmote(target.rivalUid, target.name, emote) },
            onDismiss = { chattingRival = null }
        )
    }

    chattingGroup?.let { grp ->
        val msgs by remember(grp.id) { observeGroupMessages(grp.id) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        SocialChatDialog(
            title = "SQUAD CHAT • ${grp.name}",
            subtitle = "${grp.memberUids.size} members • Motivate or talk trash",
            currentUserId = currentUserId,
            messages = msgs,
            isLeading = true,
            showEmotes = true,
            onSendMessage = { txt, msgType -> onSendGroupMessage(grp, txt, msgType) },
            onSendEmote = { emote -> onSendGroupMessage(grp, emote.tauntText, "EMOTE") },
            onDismiss = { chattingGroup = null }
        )
    }

    if (showAddFriendDialog) {
        AddFriendDialog(
            onDismiss = { showAddFriendDialog = false },
            onImportCode = { code, tag, pin ->
                onAddRivalFromCode(code, tag, pin)
                showAddFriendDialog = false
            },
            onAddManual = { name, tag, level, weeklyXp, workouts, streak, goalXp, pin, charClass, auraKey ->
                onAddManualRival(name, tag, level, weeklyXp, workouts, streak, goalXp, pin, charClass, auraKey)
                showAddFriendDialog = false
            }
        )
    }

    editingRival?.let { rival ->
        EditRivalStatsDialog(
            rival = rival,
            onDismiss = { editingRival = null },
            onSave = { weeklyXp, workouts, streak, goalXp ->
                onUpdateRivalStats(rival, weeklyXp, workouts, streak, goalXp)
                editingRival = null
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            friends = uiState.rivals,
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { name, desc, invitedUids ->
                onCreateGroup(name, desc, invitedUids)
                showCreateGroupDialog = false
            }
        )
    }

    if (showJoinGroupDialog) {
        JoinByCodeDialog(
            title = "JOIN GROUP",
            label = "Group Invite Code",
            placeholder = "GRP-7K2M9P",
            helper = "Enter a 10-character Group Code shared by your friend.",
            onDismiss = { showJoinGroupDialog = false },
            onJoin = { code ->
                onJoinGroupByCode(code)
                showJoinGroupDialog = false
            }
        )
    }

    if (showCreateCompetitionDialog) {
        CreateCompetitionDialog(
            friends = uiState.rivals,
            groups = groupsList,
            preselectedGroup = preselectedGroupForComp,
            onDismiss = {
                showCreateCompetitionDialog = false
                preselectedGroupForComp = null
            },
            onCreateCompetition = { title, metric, timeframe, targetValue, groupId, groupName, invitedUids ->
                onCreateCompetition(title, metric, timeframe, targetValue, groupId, groupName, invitedUids)
                showCreateCompetitionDialog = false
                preselectedGroupForComp = null
                selectedTab = 1
            }
        )
    }

    if (showJoinCompetitionDialog) {
        JoinByCodeDialog(
            title = "JOIN CHALLENGE",
            label = "Challenge Invite Code",
            placeholder = "CMP-8Q4L2N",
            helper = "Enter the short Challenge Code shared by the organizer.",
            onDismiss = { showJoinCompetitionDialog = false },
            onJoin = { code ->
                onJoinCompetitionByCode(code)
                showJoinCompetitionDialog = false
            }
        )
    }
}

@Composable
private fun FriendRequestCard(
    request: CloudFriendRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    SystemCard(glowColor = soloColors.emerald, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Lv.${request.senderLevel} • Rank ${request.senderRank} • ${request.senderCharacterClass}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (request.senderFriendCode.isNotBlank()) {
                    Text(
                        text = "Code: ${request.senderFriendCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = soloColors.cyan
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.emerald,
                        contentColor = ObsidianBg
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("accept_friend_request_${request.senderUid}")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Accept", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDecline,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("decline_friend_request_${request.senderUid}")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Decline request", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HeadToHeadDuelCard(
    profile: HunterProfileEntity,
    myWorkouts: Int,
    rival: RivalEntity,
    numberFmt: NumberFormat,
    onOpenChat: () -> Unit,
    onSendEmote: (LeaderEmoteOption) -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val goal = rival.challengeGoalXp.coerceAtLeast(300)
    val diff = profile.weeklyXp - rival.weeklyXp
    val isLeading = diff >= 0
    val statusText = when {
        diff > 0 -> "YOU LEAD BY +$diff XP!"
        diff < 0 -> "${rival.name.uppercase()} LEADS BY +${-diff} XP!"
        else -> "TIED HEAD-TO-HEAD!"
    }
    val mySteps = maxOf(profile.weeklySteps, profile.todaySteps)
    val rivalSteps = maxOf(rival.weeklySteps, rival.todaySteps)

    SystemCard(glowColor = soloColors.gold, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "1V1 HEAD-TO-HEAD DUEL",
                style = MaterialTheme.typography.labelLarge,
                color = soloColors.gold
            )
            OutlinedButton(
                onClick = onOpenChat,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp).testTag("duel_chat_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = soloColors.cyan)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Chat & Trash Talk", style = MaterialTheme.typography.labelSmall, color = soloColors.cyan)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleLarge,
            color = if (isLeading) soloColors.cyan else soloColors.crimson
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg.copy(alpha = 0.7f))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimeHunterAvatar(
                    level = profile.level,
                    characterClass = profile.characterClass,
                    bodyType = profile.bodyType,
                    headgearKey = profile.headgearKey,
                    auraKey = profile.auraKey,
                    hairStyle = profile.hairStyle,
                    hairColorKey = profile.hairColorKey,
                    skinToneKey = profile.skinToneKey,
                    weaponKey = profile.weaponKey,
                    isPowerBurst = diff > 0,
                    modifier = Modifier.width(96.dp).height(130.dp)
                )
                Text(profile.hunterName, style = MaterialTheme.typography.labelLarge, color = resolveAuraColor(profile.auraKey))
            }

            Text(
                text = "VS",
                style = MaterialTheme.typography.headlineMedium,
                color = soloColors.gold
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimeHunterAvatar(
                    level = rival.level,
                    characterClass = rival.characterClass,
                    bodyType = rival.bodyType,
                    headgearKey = rival.headgearKey,
                    auraKey = rival.auraKey,
                    hairStyle = rival.hairStyle,
                    hairColorKey = rival.hairColorKey,
                    skinToneKey = rival.skinToneKey,
                    weaponKey = rival.weaponKey,
                    isPowerBurst = diff < 0,
                    faceLeft = true,
                    modifier = Modifier.width(96.dp).height(130.dp)
                )
                Text(rival.name, style = MaterialTheme.typography.labelLarge, color = resolveAuraColor(rival.auraKey))
            }
        }

        // Leader Emotes Bar (Flex + notify rival when leading!)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (isLeading) "LEADER EMOTES (TAP TO FLEX & NOTIFY ${rival.name.uppercase()}):"
            else "Pass ${rival.name} in Weekly XP to unlock Leader Emote alerts:",
            style = MaterialTheme.typography.labelSmall,
            color = if (isLeading) soloColors.gold else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuestGenerator.leaderEmotes.forEach { emote ->
                Button(
                    onClick = { onSendEmote(emote) },
                    enabled = isLeading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.gold,
                        contentColor = ObsidianBg,
                        disabledContainerColor = SlateSurface,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("duel_emote_${emote.key}")
                ) {
                    Text("${emote.emoji} ${emote.label}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${profile.hunterName} (Lv.${profile.level})",
                style = MaterialTheme.typography.titleMedium,
                color = soloColors.cyan
            )
            Text(
                text = "${profile.weeklyXp} XP • ${numberFmt.format(mySteps)} steps • $myWorkouts lifts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (profile.weeklyXp.toFloat() / goal.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = soloColors.cyan,
            trackColor = ObsidianBg
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${rival.name} (${rival.relationshipTag} • Lv.${rival.level})",
                style = MaterialTheme.typography.titleMedium,
                color = soloColors.violet
            )
            Text(
                text = "${rival.weeklyXp} XP • ${numberFmt.format(rivalSteps)} steps • ${rival.weeklyWorkouts} lifts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (rival.weeklyXp.toFloat() / goal.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = soloColors.violet,
            trackColor = ObsidianBg
        )
    }
}

@Composable
private fun LeaderboardRowCard(
    position: Int,
    row: LeaderboardRow,
    numberFmt: NumberFormat,
    onChat: () -> Unit,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val posColor = when (position) {
        1 -> soloColors.gold
        2 -> soloColors.cyan
        3 -> soloColors.violet
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    SystemCard(
        glowColor = if (row.isSelf) soloColors.cyan else posColor,
        highlighted = row.isSelf || (row.rivalEntity?.isPinned == true)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(posColor.copy(alpha = 0.16f))
                    .border(1.dp, posColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$position",
                    style = MaterialTheme.typography.labelLarge,
                    color = posColor
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            AnimeHunterAvatar(
                level = row.level,
                characterClass = row.characterClass,
                bodyType = row.bodyType,
                headgearKey = row.headgearKey,
                auraKey = row.auraKey,
                hairStyle = row.hairStyle,
                hairColorKey = row.hairColorKey,
                skinToneKey = row.skinToneKey,
                weaponKey = row.weaponKey,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RankBadge(rank = row.rank)
                    if (row.rivalEntity?.rivalUid?.isNotBlank() == true) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = soloColors.emerald
                        )
                    }
                }
                Text(
                    text = "${row.tag} • Lv.${row.level} • ${numberFmt.format(row.weeklySteps)} steps • ${row.weeklyWorkouts} lifts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${row.weeklyXp}",
                    style = MaterialTheme.typography.titleLarge,
                    color = soloColors.cyan
                )
                Text(
                    text = "WK XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!row.isSelf && row.rivalEntity != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Chat & Motivate",
                        tint = soloColors.emerald
                    )
                }
                IconButton(onClick = onPin) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pin as main 1v1 duel",
                        tint = if (row.rivalEntity.isPinned) soloColors.gold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Update friend stats",
                        tint = soloColors.cyan
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove friend",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CompetitionCard(
    data: CompetitionWithStandings,
    currentUserId: String,
    numberFmt: NumberFormat,
    onCopyInvite: (String) -> Unit,
    onShareInvite: (CloudCompetition) -> Unit,
    onCompleteOrLeave: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val comp = data.competition
    val metric = CompetitionMetric.fromKey(comp.metricType)
    val timeframe = CompetitionTimeframe.fromKey(comp.timeframe)
    val isActive = comp.status == "ACTIVE"
    val isCreator = comp.creatorUid == currentUserId

    SystemCard(
        glowColor = if (isActive) soloColors.gold else soloColors.emerald,
        highlighted = isActive
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillChip(text = metric.label, color = soloColors.cyan)
                    PillChip(text = timeframe.label, color = soloColors.gold)
                    PillChip(
                        text = if (isActive) "LIVE" else "COMPLETED",
                        color = if (isActive) soloColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = comp.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (comp.groupName.isNotBlank()) {
                    Text(
                        text = "Group: ${comp.groupName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = soloColors.violet
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onCopyInvite(comp.inviteCode) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy challenge code", tint = soloColors.cyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onShareInvite(comp) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Share, contentDescription = "Share challenge code", tint = soloColors.cyan, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = comp.inviteCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.cyan
                )
            }
        }

        if (comp.targetValue > 0L && data.standings.isNotEmpty()) {
            val leaderScore = data.standings.first().score
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Leader vs Goal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${numberFmt.format(leaderScore)} / ${numberFmt.format(comp.targetValue)} ${metric.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.gold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (leaderScore.toFloat() / comp.targetValue.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = soloColors.gold,
                trackColor = ObsidianBg
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "STANDINGS (${data.standings.size} MEMBERS)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            data.standings.forEachIndexed { idx, row ->
                val rankColor = when (idx) {
                    0 -> soloColors.gold
                    1 -> soloColors.cyan
                    2 -> soloColors.violet
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (row.isSelf) soloColors.cyan.copy(alpha = 0.08f) else ObsidianBg.copy(alpha = 0.65f))
                        .border(
                            width = 1.dp,
                            color = if (idx == 0) soloColors.gold.copy(alpha = 0.6f) else SystemBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${idx + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = rankColor,
                        modifier = Modifier.width(28.dp)
                    )
                    AnimeHunterAvatar(
                        level = row.level,
                        characterClass = row.characterClass,
                        bodyType = row.bodyType,
                        headgearKey = row.headgearKey,
                        auraKey = row.auraKey,
                        hairStyle = row.hairStyle,
                        hairColorKey = row.hairColorKey,
                        skinToneKey = row.skinToneKey,
                        weaponKey = row.weaponKey,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.hunterName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lv.${row.level} • Rank ${row.rank}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${numberFmt.format(row.score)} ${metric.unitLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (idx == 0) soloColors.gold else soloColors.cyan
                    )
                }
            }
        }

        if (isActive || !isCreator) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCompleteOrLeave) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (isCreator) soloColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isCreator) "Finish Challenge" else "Leave Challenge",
                        color = if (isCreator) soloColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCard(
    data: GroupWithMembers,
    currentUserId: String,
    numberFmt: NumberFormat,
    onCopyInvite: (String) -> Unit,
    onShareInvite: (CloudHunterGroup) -> Unit,
    onOpenSquadChat: () -> Unit,
    onCreateGroupChallenge: () -> Unit,
    onLeaveGroup: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    val group = data.group
    val isCreator = group.creatorUid == currentUserId

    SystemCard(glowColor = soloColors.violet, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${group.memberUids.size} members • Code: ${group.inviteCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.cyan
                )
            }
            Row {
                IconButton(onClick = { onCopyInvite(group.inviteCode) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy group code", tint = soloColors.cyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onShareInvite(group) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share group code", tint = soloColors.cyan, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (data.members.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                data.members.forEach { member ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBg.copy(alpha = 0.7f))
                            .border(1.dp, SystemBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        AnimeHunterAvatar(
                            level = member.level.toInt().coerceAtLeast(1),
                            characterClass = member.characterClass,
                            bodyType = member.bodyType,
                            headgearKey = member.headgearKey,
                            auraKey = member.auraKey,
                            hairStyle = member.hairStyle,
                            hairColorKey = member.hairColorKey,
                            skinToneKey = member.skinToneKey,
                            weaponKey = member.weaponKey,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = member.hunterName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${numberFmt.format(maxOf(member.weeklySteps, member.todaySteps))} steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = soloColors.cyan
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCreateGroupChallenge,
                modifier = Modifier.weight(1f).testTag("create_group_challenge_${group.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.gold,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Challenge", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenSquadChat,
                modifier = Modifier.testTag("squad_chat_${group.id}")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = soloColors.cyan)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Chat", style = MaterialTheme.typography.labelMedium, color = soloColors.cyan)
            }
            OutlinedButton(onClick = onLeaveGroup) {
                Text(if (isCreator) "Disband" else "Leave", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun PillChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
