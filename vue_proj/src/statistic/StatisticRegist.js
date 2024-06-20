import 'axios';
import axios from "axios";

export class StatisticRegist{
    computers = [];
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
    getComputers(date1, date2){
        return axios.get(this.URL + "/statistic/register?dateFrom=" + this.formatDate(date1) + "&dateTo=" + this.formatDate(date2))
            .then(response => {
                this.computers = response.data;
            })
            .catch(error => {
                console.log(error);
            });
    }
    async formStat(date1, date2){
        await this.getComputers(date1, date2)
        let dataCount = {};
        this.computers.sort(function(a,b){
            return new Date(a.registrationDate.split('-').reverse().join('-')) - new Date(b.registrationDate.split('-').reverse().join('-'));
          });
        for(let computer of this.computers){
            dataCount[computer.registrationDate] = (dataCount[computer.registrationDate] || 0) + 1;
        }
        console.log(dataCount);
        return dataCount;
    }
}