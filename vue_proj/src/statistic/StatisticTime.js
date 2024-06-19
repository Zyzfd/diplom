import 'axios';
import axios from "axios";

export class StatisticTime{
    computersWithTime = [];
    URL = "https://api.remote-administration.zyzf.space";
    formatDate(date) {
      let d = new Date(date),
          month = '' + (d.getMonth() + 1),
          day = '' + d.getDate(),
          year = d.getFullYear();
  
      if (month.length < 2) 
          month = '0' + month;
      if (day.length < 2) 
          day = '0' + day;
  
      return [day, month, year].join('-');
  }
    getComputersWithTime(date1, date2){
      return axios.get(this.URL + "/statistic/alive?dateFrom=" + this.formatDate(date1) + "&dateTo=" + this.formatDate(date2))
          .then(response => {
              this.computersWithTime = response.data;
          })
          .catch(error => {
              console.log(error);
          });
    }
    async formStat(date1, date2){
        await this.getComputersWithTime(date1, date2)
        this.computersWithTime = this.computersWithTime.filter(item => item.aliveTime > 0);
        return this.computersWithTime;
    }
}