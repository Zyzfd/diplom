import 'axios';
import axios from "axios";

export class StatisticTime{
    //временное решение, потом будем использовать нормальные запросы
    computersWithTime = [
        {
          "id": "1",
          "status": true,
          "name": "Компуктер1",
          "ip": "192.158.1.38",
          "mac": "00-50-B6-5B-CA-6A",
          "os": "Debian linux",
          "date": "20-05-2024",
          "time": 3
        },
        {
          "id": "2",
          "status": false,
          "name": "Компуктер2",
          "ip": "192.158.1.39",
          "mac": "00-51-B6-5B-CA-7A",
          "os": "Ubuntu linux",
          "date": "23-05-2024",
          "time": 6
        },
        {
          "id": "3",
          "status": true,
          "name": "Аякомпьютер",
          "ip": "192.158.1.40",
          "mac": "00-51-B6-5B-CA-8A",
          "os": "Mint linux",
          "date": "23-05-2024",
          "time": 2
        },
        {
          "id": "4",
          "status": false,
          "name": "персональный",
          "ip": "192.158.1.41",
          "mac": "00-51-B6-5B-CA-9A",
          "os": "Fedora linux",
          "date": "22-05-2024",
          "time": 3
        }
      ];
    formStat(date1, date2){
        this.computersWithTime = this.computersWithTime.filter(item => item.time > 0);
        return this.computersWithTime;
    }
}