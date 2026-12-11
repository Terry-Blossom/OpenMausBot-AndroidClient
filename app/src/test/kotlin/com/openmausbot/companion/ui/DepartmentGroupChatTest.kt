package com.openmausbot.companion.ui

import com.openmausbot.companion.core.GroupResponder
import com.openmausbot.companion.core.Room
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Department group chats stay off Home. Everyone, unsectioned rooms, and DMs do not. */
class DepartmentGroupChatTest {
    @Test
    fun aSectionedGroupThatIsNotEveryoneOrADmIsADepartmentChat() {
        assertTrue(room(name = "Launch", section = "Research").isDepartmentGroupChat())
    }

    @Test
    fun everyoneRoomsAreNotDepartmentChats() {
        assertFalse(room(name = "Everyone", section = "Research").isDepartmentGroupChat())
        assertFalse(room(name = "everyone").isDepartmentGroupChat())
        assertFalse(room(name = "全員", section = "Ops").isDepartmentGroupChat())
        assertFalse(room(id = "default-group:team", name = "Team", section = "Ops").isDepartmentGroupChat())
    }

    @Test
    fun aBlankSectionIsNotADepartmentChat() {
        assertFalse(room(name = "General", section = null).isDepartmentGroupChat())
        assertFalse(room(name = "General", section = "").isDepartmentGroupChat())
        assertFalse(room(name = "General", section = "  ").isDepartmentGroupChat())
    }

    @Test
    fun aDirectMessageIsNotADepartmentChat() {
        assertFalse(room(name = "Scout", section = "Research", dm = true).isDepartmentGroupChat())
    }

    private fun room(
        id: String = "room",
        name: String = "Room",
        section: String? = null,
        dm: Boolean? = null,
    ) = Room(
        id = id,
        threadId = "t",
        name = name,
        memberIds = emptyList(),
        defaultResponder = GroupResponder("auto"),
        bulletin = "",
        unread = false,
        createdAt = 0.0,
        dm = dm,
        section = section,
    )
}
