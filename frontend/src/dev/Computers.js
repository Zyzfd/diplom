export const Computers = {
  getTreeNodesData() {
    return [
      {
        category: 'class1',
        items: [
          {
            id: '1',
            name: 'PC1',
            ip: '192.168.0.100',
            mac: '0a:f5:fc:38:b5:01',
            os: 'Debian',
            alive: 'true',
            registrationDate: '14.04.2025',
            isUpdate: false,
          },
          {
            id: '2',
            name: 'PC2',
            ip: '192.168.0.101',
            mac: '0a:f5:fc:38:b5:02',
            os: 'Debian',
            alive: 'true',
            registrationDate: '14.04.2025',
            isUpdate: false,
          },
        ],
      },
      {
        category: 'class2',
        items: [
          {
            id: '3',
            name: 'PC3',
            ip: '192.168.0.102',
            mac: '0a:f5:fc:38:b5:03',
            os: 'Debian',
            alive: 'true',
            registrationDate: '14.04.2025',
            isUpdate: false,
          },
          {
            id: '4',
            name: 'PC4',
            ip: '192.168.0.103',
            mac: '0a:f5:fc:38:b5:04',
            os: 'Debian',
            alive: 'true',
            registrationDate: '14.04.2025',
            isUpdate: false,
          },
        ],
      },
    ]
  },

  getTreeTableNodesData() {
    return [
      {
        key: '0',
        data: {
          name: 'class1',
          ip: '',
          os: '',
          alive: '',
        },
        children: [
          {
            key: '0-0',
            data: {
              name: 'PC1',
              ip: '192.168.0.100',
              os: 'Debian',
              alive: 'true',
            },
          },
          {
            key: '0-1',
            data: {
              name: 'PC2',
              ip: '192.168.0.101',
              os: 'Debian',
              alive: 'true',
            },
          },
        ],
      },
      {
        key: '1',
        data: {
          name: 'class2',
          ip: '',
          os: '',
          alive: '',
        },
        children: [
          {
            key: '1-0',
            data: {
              name: 'PC3',
              ip: '192.168.0.102',
              os: 'Debian',
              alive: 'true',
            },
          },
          {
            key: '1-1',
            data: {
              name: 'PC4',
              ip: '192.168.0.103',
              os: 'Debian',
              alive: 'true',
            },
          },
        ],
      },
    ]
  },

  getTreeTableNodes() {
    return Promise.resolve(this.getTreeTableNodesData())
  },

  getTreeNodes() {
    return Promise.resolve(this.getTreeNodesData())
  },
}
