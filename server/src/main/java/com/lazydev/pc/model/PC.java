package com.lazydev.pc.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.program.model.Program;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pcs")
public class PC {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String name;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 4, max = 64)
  @Getter
  @Setter
  private String ip;

  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  @Getter
  @Setter
  private String mac;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Getter
  @Setter
  private String os;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean alive;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  @JsonFormat(pattern = "dd-MM-yyyy")
  private Date registrationDate;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean isUpdate;

  @Column(nullable = true, length = 64)
  @Size(min = 1, max = 64)
  @Pattern(regexp = "^((25[0-5]|2[0-4]\\d|1?\\d?\\d)(\\.|$)){4}$",
      message = "broadcastIp must be a valid IPv4 address")
  @Getter
  @Setter
  private String broadcastIp;

  @Column(nullable = true)
  @Getter
  @Setter
  private Integer wolPort;

  @Column(nullable = true, length = 64)
  @Size(max = 64)
  @Getter
  @Setter
  private String clientVersion;

  @Column(nullable = true)
  @Min(1)
  @Max(65535)
  @Getter
  @Setter
  private Integer clientPort;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopEnabled;

  @JsonIgnore
  @Enumerated(EnumType.STRING)
  @Column(nullable = true, length = 16)
  @Getter
  @Setter
  private RemoteDesktopProtocol remoteDesktopProtocol;

  @JsonIgnore
  @Column(nullable = true, length = 255)
  @Size(max = 255)
  @Getter
  @Setter
  private String remoteDesktopHost;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Integer remoteDesktopPort;

  @JsonIgnore
  @Column(nullable = true, length = 128)
  @Size(max = 128)
  @Getter
  @Setter
  private String remoteDesktopUsername;

  @JsonIgnore
  @Column(nullable = true, length = 128)
  @Size(max = 128)
  @Getter
  @Setter
  private String remoteDesktopDomain;

  @JsonIgnore
  @Column(nullable = true, length = 4096)
  @Size(max = 4096)
  @Getter
  @Setter
  private String remoteDesktopEncryptedPassword;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopReadOnly;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopVncEnabled;

  @JsonIgnore
  @Column(nullable = true, length = 255)
  @Size(max = 255)
  @Getter
  @Setter
  private String remoteDesktopVncHost;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Integer remoteDesktopVncPort;

  @JsonIgnore
  @Column(nullable = true, length = 4096)
  @Size(max = 4096)
  @Getter
  @Setter
  private String remoteDesktopVncEncryptedPassword;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Long remoteDesktopVncCredentialId;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopVncReadOnly;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopRdpEnabled;

  @JsonIgnore
  @Column(nullable = true, length = 255)
  @Size(max = 255)
  @Getter
  @Setter
  private String remoteDesktopRdpHost;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Integer remoteDesktopRdpPort;

  @JsonIgnore
  @Column(nullable = true, length = 128)
  @Size(max = 128)
  @Getter
  @Setter
  private String remoteDesktopRdpUsername;

  @JsonIgnore
  @Column(nullable = true, length = 128)
  @Size(max = 128)
  @Getter
  @Setter
  private String remoteDesktopRdpDomain;

  @JsonIgnore
  @Column(nullable = true, length = 4096)
  @Size(max = 4096)
  @Getter
  @Setter
  private String remoteDesktopRdpEncryptedPassword;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Long remoteDesktopRdpCredentialId;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Boolean remoteDesktopSshEnabled;

  @JsonIgnore
  @Column(nullable = true, length = 255)
  @Size(max = 255)
  @Getter
  @Setter
  private String remoteDesktopSshHost;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Integer remoteDesktopSshPort;

  @JsonIgnore
  @Column(nullable = true, length = 128)
  @Size(max = 128)
  @Getter
  @Setter
  private String remoteDesktopSshUsername;

  @JsonIgnore
  @Column(nullable = true, length = 4096)
  @Size(max = 4096)
  @Getter
  @Setter
  private String remoteDesktopSshEncryptedPassword;

  @JsonIgnore
  @Column(nullable = true)
  @Getter
  @Setter
  private Long remoteDesktopSshCredentialId;

  @NotNull
  @Getter
  @Setter
  @ManyToOne
  @JsonBackReference
  private PCGroup pcGroup;

  @OneToMany(mappedBy = "pc", cascade = CascadeType.ALL, orphanRemoval = true)
  @Getter
  @Setter
  @JsonManagedReference
  private List<Program> programs;

  @JsonProperty("pcGroupId")
  public Long getPcGroupId() {
    return pcGroup == null ? null : pcGroup.getId();
  }

  @JsonProperty("pcGroupName")
  public String getPcGroupName() {
    return pcGroup == null ? null : pcGroup.getName();
  }

  public PC(String name, String ip, String mac, String os, Boolean alive,
      PCGroup pcGroup) {
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
    this.isUpdate = false;
    this.pcGroup = pcGroup;
  }

  public PC(Long id, String name, String ip, String mac, String os,
      Boolean alive, Date registrationDate, Boolean isUpdate, PCGroup pcGroup) {
    this.id = id;
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
    this.registrationDate = registrationDate;
    this.isUpdate = isUpdate;
    this.pcGroup = pcGroup;
  }

  public PC(String name, String ip, String mac, String os, Boolean alive,
      PCGroup pcGroup, List<Program> programs) {
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
    this.isUpdate = false;
    this.pcGroup = pcGroup;
    this.programs = programs;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    PC pc = (PC) o;
    return Objects.equals(id, pc.id) && Objects.equals(name, pc.name)
        && Objects.equals(ip, pc.ip) && Objects.equals(mac, pc.mac)
        && Objects.equals(os, pc.os)
        && Objects.equals(registrationDate, pc.registrationDate)
        && Objects.equals(pcGroup, pc.pcGroup);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, ip, mac, os, registrationDate, pcGroup);
  }
}
