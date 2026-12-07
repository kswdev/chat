package net.study.videocall.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class RoomJoinTest {

    private Room room;
    private final AtomicLong idSequence = new AtomicLong();

    @BeforeEach
    void setRoom() {
        Peer creator = newPeer();
        this.room = Room.create("test-1", "test-name", creator);
    }

    @DisplayName("한 명이 입장하면 인원이 2가 된다.")
    @Test
    void when_a_peer_joins_room_then_rooms_size_should_two() {
        // given
        Peer peer = newPeer();

        // when
        room.join(peer);

        // then
        assertTrue(room.isJoined(peer));
        assertThat(room.size()).isEqualTo(2);
    }

    @DisplayName("두 명이 입장하면 총 인원은 여전히 3이 된다.")
    @Test
    void when_two_peers_join_room_then_rooms_size_should_three() {
        // given
        Peer first = newPeer();
        Peer second = newPeer();

        // when & then
        room.join(first);
        room.join(second);

        assertTrue(room.isJoined(first));
        assertTrue(room.isJoined(second));
        assertThat(room.size()).isEqualTo(3);
    }

    @DisplayName("같은 참가자가 두 번 참가해도 참가 인원은 변하지 않는다.")
    @Test
    void when_joined_peer_again_request_join_then_room_size_is_not_change() {
        // given
        Peer first = newPeer();
        room.join(first);
        int previousJoinCount = room.size();

        // when
        room.join(first);
        int afterDuplicatelyJoinCount = room.size();

        // then
        assertTrue(room.isJoined(first));
        assertThat(room.size()).isEqualTo(2);
        assertEquals(previousJoinCount, afterDuplicatelyJoinCount);
    }

    @DisplayName("4명까지 입장할 수 있고, 정원을 넘기면 에러를 발생시킨다.")
    @Test
    void when_exceeding_the_room_capacity_then_occur_error() {
        // given
        Room fullRoom = fullRoom();
        Peer peer = newPeer();

        // when & then
        assertThatThrownBy(() -> fullRoom.join(peer))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("방이 가득 찼습니다.");
    }

    private Peer createPeer(Long id, String name) {
        return Peer.create(id, name);
    }

    private Peer newPeer() {
        long id = idSequence.incrementAndGet();
        return createPeer(id, "peer-" + id);   // 실제 Peer 생성 방식에 맞게 수정
    }

    private Room fillUp(Room room) {
        while (!room.isFull()) {
            room.join(newPeer());
        }
        return room;
    }

    private Room fullRoom() {
        return fillUp(Room.create("room-1", "test-room", newPeer()));
    }
}
