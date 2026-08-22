package com.kunalv.regenos.lifelog

import com.kunalv.regenos.lifelog.alarm.executeAlarmLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifelogAlarmReceiverTest {
    @Test
    fun `test reschedule-first ordering is preserved`() {
        val callOrder = mutableListOf<String>()
        
        executeAlarmLogic(
            isActive = true,
            scheduleNextPing = { callOrder.add("schedule") },
            postNotification = { callOrder.add("notify") }
        )
        
        assertEquals(2, callOrder.size)
        assertEquals("schedule", callOrder[0])
        assertEquals("notify", callOrder[1])
    }
    
    @Test
    fun `test no actions if day is inactive`() {
        val callOrder = mutableListOf<String>()
        
        executeAlarmLogic(
            isActive = false,
            scheduleNextPing = { callOrder.add("schedule") },
            postNotification = { callOrder.add("notify") }
        )
        
        assertTrue(callOrder.isEmpty())
    }
}
