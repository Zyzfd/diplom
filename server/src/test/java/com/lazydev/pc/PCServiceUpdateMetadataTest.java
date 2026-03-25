package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetJobRepository;
import com.lazydev.util.validation.ValidatorUtil;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PCServiceUpdateMetadataTest {

  @Test
  void updateMetadataChangesNameAndGroup() {
    PCGroup oldGroup = new PCGroup(1L, "group-old", null);
    PCGroup newGroup = new PCGroup(2L, "group-new", null);
    PC pc = new PC(10L, "pc-old", "192.168.0.10", "AA:BB:CC:DD:EE:01", "Windows", true,
        new Date(), false, oldGroup);

    PCRepository pcRepository = (PCRepository) Proxy.newProxyInstance(
        PCRepository.class.getClassLoader(),
        new Class<?>[]{PCRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          return switch (method.getName()) {
            case "findById" -> Optional.of(pc);
            case "save" -> args[0];
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });

    Map<Long, PCGroup> groups = new HashMap<>(
        Map.of(oldGroup.getId(), oldGroup, newGroup.getId(), newGroup));
    PCGroupRepository pcGroupRepository = (PCGroupRepository) Proxy.newProxyInstance(
        PCGroupRepository.class.getClassLoader(),
        new Class<?>[]{PCGroupRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcGroupRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          if ("findById".equals(method.getName())) {
            return Optional.ofNullable(groups.get((Long) args[0]));
          }
          if ("findByNameIgnoreCase".equals(method.getName())) {
            String name = ((String) args[0]).trim();
            return groups.values().stream()
                .filter(group -> group.getName().equalsIgnoreCase(name))
                .findFirst();
          }
          if ("save".equals(method.getName())) {
            PCGroup saved = (PCGroup) args[0];
            Long nextId = groups.keySet().stream().mapToLong(Long::longValue).max().orElse(0L) + 1L;
            ReflectionSupport.setId(saved, nextId);
            groups.put(nextId, saved);
            return saved;
          }
          throw new UnsupportedOperationException(method.getName());
        });

    PCService service = new PCService(
        pcRepository,
        (PCRegistrationRepository) Proxy.newProxyInstance(
            PCRegistrationRepository.class.getClassLoader(),
            new Class<?>[]{PCRegistrationRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        pcGroupRepository,
        (ProgramRepository) Proxy.newProxyInstance(
            ProgramRepository.class.getClassLoader(),
            new Class<?>[]{ProgramRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        (SoftwareInstallTargetJobRepository) Proxy.newProxyInstance(
            SoftwareInstallTargetJobRepository.class.getClassLoader(),
            new Class<?>[]{SoftwareInstallTargetJobRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        null,
        null,
        new ValidatorUtil());

    PC updated = service.updateMetadata(pc.getId(), "  pc-new  ", newGroup.getId(), null);

    assertThat(updated.getName()).isEqualTo("pc-new");
    assertThat(updated.getPcGroup()).isEqualTo(newGroup);
  }

  @Test
  void updateMetadataCreatesNewGroupFromName() {
    PCGroup oldGroup = new PCGroup(1L, "group-old", null);
    PC pc = new PC(10L, "pc-old", "192.168.0.10", "AA:BB:CC:DD:EE:01", "Windows", true,
        new Date(), false, oldGroup);

    PCRepository pcRepository = (PCRepository) Proxy.newProxyInstance(
        PCRepository.class.getClassLoader(),
        new Class<?>[]{PCRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          return switch (method.getName()) {
            case "findById" -> Optional.of(pc);
            case "save" -> args[0];
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });

    Map<Long, PCGroup> groups = new HashMap<>(Map.of(oldGroup.getId(), oldGroup));
    PCGroupRepository pcGroupRepository = (PCGroupRepository) Proxy.newProxyInstance(
        PCGroupRepository.class.getClassLoader(),
        new Class<?>[]{PCGroupRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcGroupRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          if ("findById".equals(method.getName())) {
            return Optional.ofNullable(groups.get((Long) args[0]));
          }
          if ("findByNameIgnoreCase".equals(method.getName())) {
            String name = ((String) args[0]).trim();
            return groups.values().stream()
                .filter(group -> group.getName().equalsIgnoreCase(name))
                .findFirst();
          }
          if ("save".equals(method.getName())) {
            PCGroup saved = (PCGroup) args[0];
            Long nextId = groups.keySet().stream().mapToLong(Long::longValue).max().orElse(0L) + 1L;
            ReflectionSupport.setId(saved, nextId);
            groups.put(nextId, saved);
            return saved;
          }
          throw new UnsupportedOperationException(method.getName());
        });

    PCService service = new PCService(
        pcRepository,
        (PCRegistrationRepository) Proxy.newProxyInstance(
            PCRegistrationRepository.class.getClassLoader(),
            new Class<?>[]{PCRegistrationRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        pcGroupRepository,
        (ProgramRepository) Proxy.newProxyInstance(
            ProgramRepository.class.getClassLoader(),
            new Class<?>[]{ProgramRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        (SoftwareInstallTargetJobRepository) Proxy.newProxyInstance(
            SoftwareInstallTargetJobRepository.class.getClassLoader(),
            new Class<?>[]{SoftwareInstallTargetJobRepository.class},
            (proxy, method, args) -> {
              throw new UnsupportedOperationException(method.getName());
            }),
        null,
        null,
        new ValidatorUtil());

    PC updated = service.updateMetadata(pc.getId(), "pc-new", null, "  New Group  ");

    assertThat(updated.getName()).isEqualTo("pc-new");
    assertThat(updated.getPcGroup().getName()).isEqualTo("New Group");
    assertThat(updated.getPcGroup().getId()).isNotNull();
    assertThat(groups.values()).extracting(PCGroup::getName).contains("New Group");
  }

  private static final class ReflectionSupport {
    private static void setId(PCGroup group, Long id) {
      try {
        java.lang.reflect.Field field = PCGroup.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(group, id);
      } catch (ReflectiveOperationException e) {
        throw new RuntimeException(e);
      }
    }
  }
}
