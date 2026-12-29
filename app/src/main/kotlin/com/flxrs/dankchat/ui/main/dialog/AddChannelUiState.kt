package com.flxrs.dankchat.ui.main.dialog

import androidx.compose.runtime.Immutable
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.channel.ChannelListing
import com.flxrs.dankchat.data.repo.channel.ChannelLiveStatus
import com.flxrs.dankchat.data.toDisplayName
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Immutable
data class AddChannelUiState(
    val content: AddChannelContent = AddChannelContent.Loading,
    val selectedChannels: ImmutableList<AddChannelItem> = persistentListOf(),
    val newChannelCount: Int = 0,
)

@Immutable
sealed interface AddChannelContent {
    data object Loading : AddChannelContent

    data object NoFollowedChannels : AddChannelContent

    data class Channels(
        val query: String,
        val sections: ImmutableList<AddChannelSection>,
        val footer: AddChannelFooter = AddChannelFooter.None,
    ) : AddChannelContent
}

@Immutable
data class AddChannelSection(
    val type: AddChannelSectionType,
    val channels: ImmutableList<AddChannelItem>,
    val expansion: AddChannelSectionExpansion = AddChannelSectionExpansion.None,
)

enum class AddChannelSectionExpansion {
    None,
    Collapsed,
    Expanded,
}

enum class AddChannelSectionType(
    val isExpandable: Boolean,
) {
    Typed(isExpandable = false),
    Live(isExpandable = true),
    Offline(isExpandable = true),
    Followed(isExpandable = true),
    More(isExpandable = false),
}

enum class AddChannelFooter {
    None,
    Loading,
    Failed,
}

@Immutable
data class AddChannelItem(
    val name: UserName,
    val displayName: String,
    val avatarUrl: String?,
    val status: ChannelLiveStatus,
    val selection: AddChannelSelection,
)

enum class AddChannelSelection {
    None,
    Selected,
    Added,
}

internal sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data object Failed : LoadState<Nothing>

    data class Loaded<T>(
        val value: T,
    ) : LoadState<T>
}

internal data class ChannelSearchResult(
    val query: String,
    val channels: List<ChannelListing>,
)

internal data class AddChannelSources(
    val live: LoadState<List<ChannelListing>> = LoadState.Loading,
    val followed: LoadState<List<ChannelListing>> = LoadState.Loading,
    val avatars: Map<UserName, String> = emptyMap(),
    val search: ChannelSearchResult? = null,
    val selected: List<ChannelListing> = emptyList(),
    val expandedSections: Set<AddChannelSectionType> = emptySet(),
) {
    private val liveChannels = live.valueOrEmpty()
    private val offlineChannels: List<ChannelListing>

    init {
        val liveNames = liveChannels.map { it.name }.toSet()
        offlineChannels = followed.valueOrEmpty().filterNot { it.name in liveNames }
    }

    fun toUiState(
        input: String,
        addedChannels: Set<UserName>,
    ): AddChannelUiState = AddChannelUiState(
        content = when (val typedName = parseChannelNames(input).firstOrNull()) {
            null -> toFollowedContent(addedChannels)
            else -> toSearchContent(typedName, addedChannels)
        },
        selectedChannels = selected.map { it.toItem(addedChannels) }.toImmutableList(),
        newChannelCount = namesToAdd(input).count { it !in addedChannels },
    )

    fun namesToAdd(input: String): List<UserName> = (selected.map { it.name } + parseChannelNames(input).map(UserName::lowercase)).distinct()

    fun select(names: List<UserName>): AddChannelSources = copy(
        selected = (selected + names.map(::findListing)).distinctBy { it.name },
    )

    fun deselect(name: UserName): AddChannelSources = copy(selected = selected.filterNot { it.name == name })

    fun toggleSection(type: AddChannelSectionType): AddChannelSources = copy(
        expandedSections = when (type) {
            in expandedSections -> expandedSections - type
            else -> expandedSections + type
        },
    )

    private fun toFollowedContent(addedChannels: Set<UserName>): AddChannelContent {
        val isWaiting = live is LoadState.Loading || (followed is LoadState.Loading && liveChannels.isEmpty())
        val hasNoFollowedChannels = followed is LoadState.Loaded && liveChannels.isEmpty() && offlineChannels.isEmpty()
        return when {
            isWaiting -> AddChannelContent.Loading

            hasNoFollowedChannels -> AddChannelContent.NoFollowedChannels

            else -> {
                // Without the live status nothing is known to be offline
                val offlineType = when (live) {
                    is LoadState.Failed -> AddChannelSectionType.Followed
                    else -> AddChannelSectionType.Offline
                }
                AddChannelContent.Channels(
                    query = "",
                    sections = sectionsOf(
                        addedChannels,
                        AddChannelSectionType.Live to liveChannels.withAddedLast(addedChannels),
                        offlineType to offlineChannels.withAddedLast(addedChannels),
                    ),
                    footer = when (followed) {
                        is LoadState.Loading -> AddChannelFooter.Loading
                        is LoadState.Failed -> AddChannelFooter.Failed
                        is LoadState.Loaded -> AddChannelFooter.None
                    },
                )
            }
        }
    }

    private fun toSearchContent(
        typedName: UserName,
        addedChannels: Set<UserName>,
    ): AddChannelContent {
        val query = typedName.value
        val name = typedName.lowercase()
        val followedChannels = liveChannels + offlineChannels
        val followedNames = followedChannels.map { it.name }.toSet()
        val followedMatches = followedChannels
            .filter { it.name != name && it.matches(query) }
            .sortedByDescending { it.name.value.startsWith(query, ignoreCase = true) }
        val moreMatches = search
            ?.channels
            .orEmpty()
            .filter { it.name != name && it.name !in followedNames }
            // Twitch also finds misspelled names, results of an earlier input stay only while they fit
            .filter { search?.query == query || it.matches(query) }

        return AddChannelContent.Channels(
            query = query,
            sections = sectionsOf(
                addedChannels,
                AddChannelSectionType.Typed to listOf(findListing(typedName)),
                AddChannelSectionType.Followed to followedMatches,
                AddChannelSectionType.More to moreMatches,
            ),
        )
    }

    private fun sectionsOf(
        addedChannels: Set<UserName>,
        vararg sections: Pair<AddChannelSectionType, List<ChannelListing>>,
    ): ImmutableList<AddChannelSection> = sections
        .filter { (_, channels) -> channels.isNotEmpty() }
        .map { (type, channels) ->
            val expansion = when {
                !type.isExpandable || channels.size <= COLLAPSED_SECTION_SIZE -> AddChannelSectionExpansion.None
                type in expandedSections -> AddChannelSectionExpansion.Expanded
                else -> AddChannelSectionExpansion.Collapsed
            }
            val visibleChannels = when (expansion) {
                AddChannelSectionExpansion.Collapsed -> channels.take(COLLAPSED_SECTION_SIZE)
                else -> channels
            }
            AddChannelSection(
                type = type,
                channels = visibleChannels.map { it.toItem(addedChannels) }.toImmutableList(),
                expansion = expansion,
            )
        }.toImmutableList()

    private fun List<ChannelListing>.withAddedLast(addedChannels: Set<UserName>): List<ChannelListing> = sortedBy { it.name in addedChannels }

    private fun findListing(typedName: UserName): ChannelListing {
        val name = typedName.lowercase()
        return liveChannels.find { it.name == name }
            ?: offlineChannels.find { it.name == name }
            ?: search?.channels?.find { it.name == name }
            ?: ChannelListing(name = name, displayName = typedName.toDisplayName())
    }

    private fun ChannelListing.matches(query: String): Boolean = name.value.contains(query, ignoreCase = true) || displayName.value.contains(query, ignoreCase = true)

    private fun ChannelListing.toItem(addedChannels: Set<UserName>) = AddChannelItem(
        name = name,
        displayName = name.formatWithDisplayName(displayName),
        avatarUrl = avatarUrl ?: avatars[name],
        status = status,
        selection = when {
            name in addedChannels -> AddChannelSelection.Added
            selected.any { it.name == name } -> AddChannelSelection.Selected
            else -> AddChannelSelection.None
        },
    )

    private fun LoadState<List<ChannelListing>>.valueOrEmpty(): List<ChannelListing> = when (this) {
        is LoadState.Loaded -> value
        else -> emptyList()
    }

    private companion object {
        const val COLLAPSED_SECTION_SIZE = 5
    }
}
