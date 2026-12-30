/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 * http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

import com.nowone.cm.exception.CmException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 로컬 네트워크 인터페이스의 IP와 MAC 주소를 조회한다.
 *
 * <p>운영체제 NIC 조회는 상대적으로 비용이 크므로 주소와 MAC 정보를 하나의 스냅샷으로 수집하여 5초간 재사용한다. preferred
 * interface 설정이 변경되거나 {@link #clearCache()}가 호출되면 다음 조회에서 즉시 새 스냅샷을 생성한다. 공개 목록 API는 캐시 내부
 * 컬렉션을 보호하기 위해 복사본을 반환한다.
 */
public final class NetUtil {

    public static final String PREFERRED_INTERFACE_PROPERTY = "net.preferred.interface";
    public static final String PREFERRED_INTERFACE_ENV = "NET_PREFERRED_INTERFACE";

    private static final String[] EXCLUDED_INTERFACE_PREFIXES = {
        "lo", "docker", "br-", "veth", "virbr", "vmnet", "vboxnet", "tun", "tap", "zt", "tailscale"
    };

    private static final char[] HEX_ARRAY = "0123456789ABCDEF".toCharArray();

    private static final long CACHE_TTL_NANOS = TimeUnit.SECONDS.toNanos(5);
    private static final Object CACHE_LOCK = new Object();
    private static final NetworkInterfaceLookup SYSTEM_NETWORK_LOOKUP = NetworkInterface::getNetworkInterfaces;

    private static volatile NetworkInterfaceLookup networkInterfaceLookup = SYSTEM_NETWORK_LOOKUP;
    private static volatile NetworkSnapshot cachedSnapshot;

    private NetUtil() {
        throw new AssertionError("No NetUtil instances");
    }

    public static String getLocalIp() {
        InetAddress inetAddress = getInetAddress();
        return inetAddress == null ? null : inetAddress.getHostAddress();
    }

    public static InetAddress getInetAddress() {
        List<InetAddress> list = getInetAddressList(false);
        if (!list.isEmpty()) {
            return list.get(0);
        }

        try {
            InetAddress localHost = InetAddress.getLocalHost();
            if (isUsableAddress(localHost, false)) {
                return localHost;
            }

        } catch (UnknownHostException ignored) {
            // Fallback 시 호스트명 해소 실패로 인한 애플리케이션 중단을 방지
        }

        return null;
    }

    public static List<String> getLocalIpList() {
        return getLocalIpList(false);
    }

    /**
     * 로컬 IP 목록을 반환한다.
     * @param isAll true면 가능한 모든 주소를 포함
     * @return IP 목록
     */
    public static List<String> getLocalIpList(boolean isAll) {
        List<InetAddress> inetList = getInetAddressList(isAll);
        List<String> result = new ArrayList<>(inetList.size());
        for (InetAddress inetAddress : inetList) {
            result.add(inetAddress.getHostAddress());
        }
        return result;
    }

    /**
     * 대표 IPv4 주소를 반환한다.
     * @return IPv4 주소, 없으면 null
     */
    public static String getLocalIpv4() {
        InetAddress inetAddress = getInet4Address();
        return inetAddress == null ? null : inetAddress.getHostAddress();
    }

    /**
     * 대표 IPv4 InetAddress를 반환한다.
     * @return Inet4Address, 없으면 null
     */
    public static InetAddress getInet4Address() {
        return getInetAddressList(false).stream()
                .filter(inet -> inet instanceof Inet4Address)
                .findFirst()
                .orElse(null);
    }

    /**
     * 대표 IPv6 주소를 반환한다. (Scope ID 제거 반영)
     * 예: fe80::1%eth0 -> fe80::1
     * @return IPv6 주소, 없으면 null
     */
    public static String getLocalIpv6() {
        InetAddress inetAddress = getInet6Address();
        return inetAddress == null ? null : cleanIpAddress(inetAddress.getHostAddress());
    }

    /**
     * 대표 IPv6 InetAddress를 반환한다.
     * @return Inet6Address, 없으면 null
     */
    public static InetAddress getInet6Address() {
        return getInetAddressList(false).stream()
                .filter(inet -> inet instanceof Inet6Address)
                .findFirst()
                .orElse(null);
    }

    /**
     * InetAddress 목록을 반환한다.
     *
     * 우선순위:
     * 1. preferred interface의 IPv4
     * 2. preferred interface의 IPv6
     * 3. 일반 우선 NIC의 IPv4
     * 4. 일반 우선 NIC의 IPv6
     * 5. fallback NIC의 IPv4
     * 6. fallback NIC의 IPv6
     *
     * @param isAll true면 가능한 모든 주소 포함
     * @return InetAddress 목록
     */
    public static List<InetAddress> getInetAddressList(boolean isAll) {
        NetworkSnapshot snapshot = getNetworkSnapshot();
        return new ArrayList<>(isAll ? snapshot.allAddresses : snapshot.usableAddresses);
    }

    private static int calculatePriority(InetAddress addr, boolean isPreferredName, boolean isNormalType) {
        int base;
        if (isPreferredName) base = 10;
        else if (isNormalType) base = 20;
        else base = 30;

        int protocolOffset = (addr instanceof Inet4Address) ? 0 : 1; // IPv4를 IPv6보다 우선시 함
        return base + protocolOffset;
    }

    public static String getMacAddress() {
        InetAddress inetAddress = getInetAddress();
        String mac = getMacAddress(inetAddress);
        if (mac != null) {
            return mac;
        }

        List<String> list = getAllMacAddress();
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 대표 MAC address를 콜론(:) 형식으로 반환한다.
     * 예: AA:BB:CC:DD:EE:FF
     * @return MAC 주소, 없으면 null
     */
    public static String getMacAddressWithColon() {
        return toMacStringWithColon(getMacAddress());
    }

    /**
     * 로컬 시스템의 MAC 주소 목록을 반환한다.
     * preferred interface에 해당하는 MAC이 가장 먼저 오도록 정렬한다.
     * @return MAC 주소 목록
     */
    public static List<String> getAllMacAddress() {
        return new ArrayList<>(getNetworkSnapshot().macAddresses);
    }

    /**
     * 로컬 시스템에서 해당 IP에 매핑되는 NIC의 MAC 주소를 반환한다.
     * 원격 호스트의 MAC을 조회하는 용도는 아니다.
     * @param ip IP 문자열
     * @return MAC 주소, 없으면 null
     */
    public static String getMacAddress(String ip) {
        if (StringCheck.isEmpty(ip)) {
            return null;
        }
        try {
            return getMacAddress(InetAddress.getByName(ip.trim()));
        } catch (UnknownHostException e) {
            throw new CmException(e);
        }
    }

    /**
     * 로컬 시스템에서 해당 InetAddress에 매핑되는 NIC의 MAC 주소를 반환한다.
     * @param inetAddress InetAddress
     * @return MAC 주소, 없으면 null
     */
    public static String getMacAddress(InetAddress inetAddress) {
        if (inetAddress == null) {
            return null;
        }
        return getNetworkSnapshot().macByAddress.get(inetAddress);
    }

    /** 캐시를 즉시 비운다. 네트워크 설정 변경을 즉시 반영해야 할 때 사용한다. */
    public static void clearCache() {
        synchronized (CACHE_LOCK) {
            cachedSnapshot = null;
        }
    }

    private static NetworkSnapshot getNetworkSnapshot() {
        String preferredInterface = getPreferredInterfaceName();
        long now = System.nanoTime();
        NetworkSnapshot snapshot = cachedSnapshot;
        if (isCacheValid(snapshot, preferredInterface, now)) {
            return snapshot;
        }

        synchronized (CACHE_LOCK) {
            snapshot = cachedSnapshot;
            if (isCacheValid(snapshot, preferredInterface, now)) {
                return snapshot;
            }

            try {
                snapshot = loadNetworkSnapshot(preferredInterface);
                cachedSnapshot = snapshot;
                return snapshot;
            } catch (SocketException e) {
                throw new CmException(e);
            }
        }
    }

    private static boolean isCacheValid(NetworkSnapshot snapshot, String preferredInterface, long now) {
        return snapshot != null
                && Objects.equals(snapshot.preferredInterface, preferredInterface)
                && now - snapshot.createdAtNanos < CACHE_TTL_NANOS;
    }

    private static NetworkSnapshot loadNetworkSnapshot(String preferredInterface) throws SocketException {
        Enumeration<NetworkInterface> interfaces = networkInterfaceLookup.getNetworkInterfaces();
        if (interfaces == null) {
            return NetworkSnapshot.empty(preferredInterface);
        }

        List<InetAddressWithPriority> usableAddresses = new ArrayList<>();
        List<InetAddressWithPriority> allAddresses = new ArrayList<>();
        List<MacWithPriority> macAddresses = new ArrayList<>();
        Map<InetAddress, String> macByAddress = new HashMap<>();

        while (interfaces.hasMoreElements()) {
            NetworkInterface networkInterface = interfaces.nextElement();
            boolean eligible = isEligibleInterface(networkInterface, false);
            boolean preferred = matchesPreferredInterface(networkInterface, preferredInterface);
            boolean normalType = !isExcludedInterfaceName(networkInterface.getName())
                    && !isExcludedInterfaceName(networkInterface.getDisplayName());
            String mac = getHardwareAddress(networkInterface);

            if (eligible && mac != null) {
                macAddresses.add(new MacWithPriority(mac, calculateMacPriority(preferred, normalType)));
            }

            Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress address = addresses.nextElement();
                if (mac != null) {
                    macByAddress.put(address, mac);
                }
                if (isUsableAddress(address, true)) {
                    allAddresses.add(
                            new InetAddressWithPriority(address, calculatePriority(address, preferred, normalType)));
                }
                if (eligible && isUsableAddress(address, false)) {
                    usableAddresses.add(
                            new InetAddressWithPriority(address, calculatePriority(address, preferred, normalType)));
                }
            }
        }

        return new NetworkSnapshot(
                preferredInterface,
                System.nanoTime(),
                sortAddresses(usableAddresses),
                sortAddresses(allAddresses),
                sortMacAddresses(macAddresses),
                Map.copyOf(macByAddress));
    }

    private static String getHardwareAddress(NetworkInterface networkInterface) {
        try {
            return toMacString(networkInterface.getHardwareAddress());
        } catch (SocketException ignored) {
            return null;
        }
    }

    private static int calculateMacPriority(boolean preferred, boolean normalType) {
        if (preferred) return 10;
        return normalType ? 20 : 30;
    }

    private static List<InetAddress> sortAddresses(List<InetAddressWithPriority> addresses) {
        return addresses.stream()
                .sorted(Comparator.comparingInt(value -> value.priority))
                .map(value -> value.address)
                .toList();
    }

    private static List<String> sortMacAddresses(List<MacWithPriority> addresses) {
        Set<String> unique = addresses.stream()
                .sorted(Comparator.comparingInt(value -> value.priority))
                .map(value -> value.mac)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return List.copyOf(unique);
    }

    static void setNetworkInterfaceLookupForTesting(NetworkInterfaceLookup lookup) {
        networkInterfaceLookup = Objects.requireNonNull(lookup);
        clearCache();
    }

    static void resetNetworkInterfaceLookupForTesting() {
        networkInterfaceLookup = SYSTEM_NETWORK_LOOKUP;
        clearCache();
    }

    /**
     * 로컬 시스템에서 해당 InetAddress에 매핑되는 NIC의 MAC 주소를 콜론(:) 형식으로 반환한다.
     * @param inetAddress InetAddress
     * @return MAC 주소, 없으면 null
     */
    public static String getMacAddressWithColon(InetAddress inetAddress) {
        return toMacStringWithColon(getMacAddress(inetAddress));
    }

    /**
     * IP가 로컬 시스템의 주소인지 검사한다.
     * @param ip IP 문자열
     * @return 로컬 주소 여부
     */
    public static boolean isLocalAddress(String ip) {
        if (StringCheck.isEmpty(ip)) {
            return false;
        }
        return getLocalIpList(true).contains(ip.trim());
    }

    /**
     * 현재 설정된 preferred interface 이름을 반환한다.
     * 우선순위:
     * 1. system property
     * 2. environment variable
     * @return preferred interface 이름, 없으면 null
     */
    public static String getConfiguredPreferredInterface() {
        return getPreferredInterfaceName();
    }

    /**
     * 특정 NIC 이름이 preferred interface 설정과 매칭되는지 검사한다.
     * exact 또는 prefix 모두 허용한다.
     * @param interfaceName 검사할 NIC 이름
     * @return 매칭 여부
     */
    public static boolean isPreferredInterface(String interfaceName) {
        if (StringCheck.isEmpty(interfaceName)) {
            return false;
        }
        String preferredInterface = getPreferredInterfaceName();
        if (StringCheck.isEmpty(preferredInterface)) {
            return false;
        }
        return matchesName(interfaceName.trim(), preferredInterface);
    }

    private static String getPreferredInterfaceName() {
        String value = System.getProperty(PREFERRED_INTERFACE_PROPERTY);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }
        value = System.getenv(PREFERRED_INTERFACE_ENV);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }
        return null;
    }

    private static boolean matchesPreferredInterface(NetworkInterface ni, String preferredInterface) {
        if (ni == null || preferredInterface == null) {
            return false;
        }
        return matchesName(ni.getName(), preferredInterface) || matchesName(ni.getDisplayName(), preferredInterface);
    }

    /**
     * exact match 또는 prefix match 지원
     */
    private static boolean matchesName(String actualName, String preferredName) {
        if (actualName == null || preferredName == null) {
            return false;
        }
        String actual = actualName.trim().toLowerCase(Locale.ROOT);
        String preferred = preferredName.trim().toLowerCase(Locale.ROOT);

        if (actual.isEmpty() || preferred.isEmpty()) {
            return false;
        }
        return actual.equals(preferred) || actual.startsWith(preferred);
    }

    private static boolean isEligibleInterface(NetworkInterface ni, boolean isAll) throws SocketException {
        if (ni == null) return false;
        if (isAll) return true;

        return ni.isUp()
                && !ni.isLoopback()
                && !ni.isVirtual()
                && !isExcludedInterfaceName(ni.getName())
                && !isExcludedInterfaceName(ni.getDisplayName());
    }

    private static boolean isUsableAddress(InetAddress inetAddress, boolean isAll) {
        if (inetAddress == null) return false;
        if (isAll) return true;

        return !inetAddress.isLoopbackAddress()
                && !inetAddress.isLinkLocalAddress()
                && !inetAddress.isMulticastAddress();
    }

    private static boolean isExcludedInterfaceName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        for (String prefix : EXCLUDED_INTERFACE_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * IP 문자열에서 IPv6 Scope ID(% 서픽스)를 제거한다.
     * 예: "fe80::1%eth0" -> "fe80::1"
     */
    private static String cleanIpAddress(String ip) {
        if (ip == null) {
            return null;
        }
        int percentIdx = ip.indexOf('%');
        return percentIdx != -1 ? ip.substring(0, percentIdx) : ip;
    }

    /**
     * 바이트 배열을 MAC 문자열(구분자 없음)로 변환한다.
     * 예: AABBCCDDEEFF
     */
    private static String toMacString(byte[] hardwareAddress) {
        if (hardwareAddress == null || hardwareAddress.length == 0) {
            return null;
        }
        char[] hexChars = new char[hardwareAddress.length * 2];
        for (int j = 0; j < hardwareAddress.length; j++) {
            int v = hardwareAddress[j] & 0xFF;
            hexChars[j * 2] = HEX_ARRAY[v >>> 4];
            hexChars[j * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }

    /**
     * 구분자 없는 MAC 문자열을 콜론(:) 형식으로 변환한다.
     * 예: AABBCCDDEEFF -> AA:BB:CC:DD:EE:FF
     */
    private static String toMacStringWithColon(String mac) {
        if (StringCheck.isEmpty(mac)) {
            return null;
        }
        String value = mac.trim();
        if (value.length() % 2 != 0) {
            return value;
        }

        StringBuilder sb = new StringBuilder(value.length() + (value.length() / 2) - 1);
        for (int i = 0; i < value.length(); i += 2) {
            if (i > 0) {
                sb.append(':');
            }
            sb.append(value, i, i + 2);
        }
        return sb.toString();
    }

    @FunctionalInterface
    interface NetworkInterfaceLookup {
        Enumeration<NetworkInterface> getNetworkInterfaces() throws SocketException;
    }

    private static final class NetworkSnapshot {
        private final String preferredInterface;
        private final long createdAtNanos;
        private final List<InetAddress> usableAddresses;
        private final List<InetAddress> allAddresses;
        private final List<String> macAddresses;
        private final Map<InetAddress, String> macByAddress;

        private NetworkSnapshot(
                String preferredInterface,
                long createdAtNanos,
                List<InetAddress> usableAddresses,
                List<InetAddress> allAddresses,
                List<String> macAddresses,
                Map<InetAddress, String> macByAddress) {
            this.preferredInterface = preferredInterface;
            this.createdAtNanos = createdAtNanos;
            this.usableAddresses = usableAddresses;
            this.allAddresses = allAddresses;
            this.macAddresses = macAddresses;
            this.macByAddress = macByAddress;
        }

        private static NetworkSnapshot empty(String preferredInterface) {
            return new NetworkSnapshot(
                    preferredInterface,
                    System.nanoTime(),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    Collections.emptyList(),
                    Collections.emptyMap());
        }
    }

    // --- 가중치 기반 정렬을 지원하기 위한 내부 DTO 클래스들 ---

    private static final class InetAddressWithPriority {
        private final InetAddress address;
        private final int priority;

        private InetAddressWithPriority(InetAddress address, int priority) {
            this.address = address;
            this.priority = priority;
        }
    }

    private static final class MacWithPriority {
        private final String mac;
        private final int priority;

        private MacWithPriority(String mac, int priority) {
            this.mac = mac;
            this.priority = priority;
        }
    }
}
